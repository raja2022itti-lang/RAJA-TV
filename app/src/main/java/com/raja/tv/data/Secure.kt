package com.raja.tv.data

import android.content.SharedPreferences
import okio.ByteString.Companion.decodeBase64
import okio.ByteString.Companion.toByteString
import java.io.ByteArrayInputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/*
 * Customer secrets on the TV (accounts, passwords, links that carry them) are kept encrypted:
 * AES-256-GCM with a random data key, and that data key is itself encrypted by a key that lives in the
 * Android Keystore (it never leaves it and is not in the code). Nothing secret is written in clear.
 */

/** A small key-value store of strings (SharedPreferences on the TV; a map in the tests). */
interface Kv {
    fun get(key: String): String?
    fun keys(): Set<String>
    /** Written now; true when the storage confirms it. */
    fun putNow(key: String, value: String): Boolean
    fun removeNow(key: String): Boolean
    fun put(key: String, value: String)
    fun remove(key: String)
}

class PrefsKv(private val sp: SharedPreferences) : Kv {
    override fun get(key: String): String? = try {
        sp.getString(key, null)
    } catch (e: ClassCastException) {
        null
    }
    override fun keys(): Set<String> = sp.all.keys
    override fun putNow(key: String, value: String) = sp.edit().putString(key, value).commit()
    override fun removeNow(key: String) = sp.edit().remove(key).commit()
    override fun put(key: String, value: String) = sp.edit().putString(key, value).apply()
    override fun remove(key: String) = sp.edit().remove(key).apply()
}

/** The key or its record is gone or damaged for good (not a passing Keystore hiccup). */
class KeyGoneException(message: String) : IOException(message)

/** Encrypts and decrypts the data key with a key the code never sees. */
interface KeyWrap {
    fun wrap(raw: ByteArray): ByteArray
    fun unwrap(blob: ByteArray): ByteArray
    /** Forgets the key (it can no longer open anything); a new one is made when next needed. */
    fun reset()
}

/** The data key's own key, kept in the Android Keystore (AES-256-GCM, made on the TV, never exported). */
class KeystoreWrap(private val alias: String = "raja_store_kek_v1") : KeyWrap {
    private fun keyStore() = java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

    private fun key(): javax.crypto.SecretKey {
        (keyStore().getKey(alias, null) as? javax.crypto.SecretKey)?.let { return it }
        val gen = javax.crypto.KeyGenerator.getInstance(android.security.keystore.KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            android.security.keystore.KeyGenParameterSpec.Builder(
                alias,
                android.security.keystore.KeyProperties.PURPOSE_ENCRYPT or android.security.keystore.KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(android.security.keystore.KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(android.security.keystore.KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return gen.generateKey()
    }

    override fun wrap(raw: ByteArray): ByteArray {
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, key())
        return c.iv + c.doFinal(raw)
    }

    override fun unwrap(blob: ByteArray): ByteArray {
        val k = keyStore().getKey(alias, null) as? javax.crypto.SecretKey ?: throw KeyGoneException("Key gone")
        if (blob.size < 12 + 16) throw KeyGoneException("Bad key record")
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, k, GCMParameterSpec(128, blob, 0, 12))
        return try {
            c.doFinal(blob, 12, blob.size - 12)
        } catch (e: javax.crypto.AEADBadTagException) {
            throw KeyGoneException("Key record damaged")
        }
    }

    override fun reset() {
        runCatching { keyStore().deleteEntry(alias) }
    }
}

/**
 * AES-256-GCM with a random data key kept wrapped by [wrap]. When the Keystore key is lost (a reset TV,
 * a damaged store), [lost] is set and a new data key is made: what was sealed before cannot be opened
 * and is treated as gone (the customer signs in again); nothing crashes. When the Keystore does not work
 * at all on a TV, [ready] is false and the caller keeps its data as before.
 */
class SecureBox(private val kv: Kv, private val wrap: KeyWrap) {
    private val random = SecureRandom()

    /** The data key could not be opened, so a new one was made. */
    var lost = false
        private set

    private val dek: SecretKeySpec? = load()

    val ready: Boolean get() = dek != null

    private fun load(): SecretKeySpec? {
        val stored = kv.get(DEK)
        if (stored != null) {
            try {
                val raw = wrap.unwrap(stored.decodeBase64()?.toByteArray() ?: throw KeyGoneException("Bad key record"))
                if (raw.size == 32) return SecretKeySpec(raw, "AES")
            } catch (e: KeyGoneException) {
                // Gone or damaged for good: below.
            } catch (e: Exception) {
                // The Keystore did not answer this time (it happens on some TVs right after start):
                // nothing is thrown away; the secrets open again next time.
                return null
            }
            lost = true
            wrap.reset()
            kv.removeNow(DEK)
        }
        return try {
            val raw = ByteArray(32).also { random.nextBytes(it) }
            val blob = wrap.wrap(raw)
            // Kept only once it opens again.
            if (!wrap.unwrap(blob).contentEquals(raw)) return null
            if (!kv.putNow(DEK, blob.toByteString().base64())) return null
            SecretKeySpec(raw, "AES")
        } catch (e: Exception) {
            null
        }
    }

    /** "g1:" + base64(iv | ciphertext+tag); [label] is bound to it (a value moved to another key does not open). */
    fun seal(plain: String, label: String): String {
        val key = dek ?: throw IllegalStateException("No key")
        val iv = ByteArray(12).also { random.nextBytes(it) }
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        c.updateAAD(label.toByteArray())
        return PREFIX + (iv + c.doFinal(plain.toByteArray(Charsets.UTF_8))).toByteString().base64()
    }

    /** The value, or null when it is not ours, was changed, or the key is gone. */
    fun open(sealed: String, label: String): String? {
        val key = dek ?: return null
        if (!sealed.startsWith(PREFIX)) return null
        return try {
            val b = sealed.substring(PREFIX.length).decodeBase64()?.toByteArray() ?: return null
            if (b.size < 12 + 16) return null
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, b, 0, 12))
            c.updateAAD(label.toByteArray())
            String(c.doFinal(b, 12, b.size - 12), Charsets.UTF_8)
        } catch (e: Exception) {
            null
        }
    }

    // --------------------------------------------------------- files (the catalogue, with every channel link)

    /** Writes an encrypted file in 64 KB pieces, each sealed on its own; the last one is marked, so a cut file is refused. */
    fun sealStream(out: OutputStream, label: String): OutputStream {
        val key = dek ?: throw IllegalStateException("No key")
        out.write(MAGIC)
        return object : OutputStream() {
            private val buf = ByteArray(CHUNK)
            private var n = 0
            private var index = 0L
            private val d = DataOutputStream(out)
            private var closed = false

            private fun chunk(last: Boolean) {
                val iv = ByteArray(12).also { random.nextBytes(it) }
                val c = Cipher.getInstance("AES/GCM/NoPadding")
                c.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
                c.updateAAD(aad(label, index, last))
                val ct = c.doFinal(buf, 0, n)
                d.writeByte(if (last) 1 else 0)
                d.writeInt(ct.size)
                d.write(iv)
                d.write(ct)
                index++
                n = 0
            }

            override fun write(b: Int) {
                if (n == CHUNK) chunk(false)
                buf[n++] = b.toByte()
            }

            override fun write(b: ByteArray, off: Int, len: Int) {
                var o = off
                var left = len
                while (left > 0) {
                    if (n == CHUNK) chunk(false)
                    val k = minOf(left, CHUNK - n)
                    System.arraycopy(b, o, buf, n, k)
                    n += k; o += k; left -= k
                }
            }

            override fun close() {
                if (closed) return
                closed = true
                chunk(true)
                d.flush()
                out.close()
            }
        }
    }

    /** Reads what [sealStream] wrote; throws when a piece was changed, swapped or the end is missing. */
    fun openStream(input: InputStream, label: String): InputStream {
        val key = dek ?: throw IOException("No key")
        val head = ByteArray(MAGIC.size)
        DataInputStream(input).readFully(head)
        if (!head.contentEquals(MAGIC)) throw IOException("Not sealed")
        val d = DataInputStream(input)
        return object : InputStream() {
            private var cur: ByteArrayInputStream? = null
            private var index = 0L
            private var done = false

            private fun next(): Boolean {
                if (done) return false
                val last = try {
                    d.readByte().toInt() == 1
                } catch (e: EOFException) {
                    throw IOException("Cut short")
                }
                val len = d.readInt()
                if (len < 16 || len > CHUNK + 16) throw IOException("Bad piece")
                val iv = ByteArray(12).also { d.readFully(it) }
                val ct = ByteArray(len).also { d.readFully(it) }
                val c = Cipher.getInstance("AES/GCM/NoPadding")
                c.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
                c.updateAAD(aad(label, index, last))
                cur = ByteArrayInputStream(c.doFinal(ct))
                index++
                done = last
                return true
            }

            override fun read(): Int {
                while (true) {
                    val r = cur?.read() ?: -1
                    if (r >= 0) return r
                    if (!next()) return -1
                }
            }

            override fun read(b: ByteArray, off: Int, len: Int): Int {
                while (true) {
                    val r = cur?.read(b, off, len) ?: -1
                    if (r > 0) return r
                    if (len == 0) return 0
                    if (!next()) return -1
                }
            }

            override fun close() = input.close()
        }
    }

    companion object {
        private const val DEK = "sec_dek"
        private const val PREFIX = "g1:"
        private const val CHUNK = 64 * 1024
        val MAGIC = "RJC1".toByteArray()

        private fun aad(label: String, index: Long, last: Boolean): ByteArray =
            ByteBuffer.allocate(label.length * 4 + 9).apply {
                put(label.toByteArray())
                putLong(index)
                put(if (last) 1 else 0)
            }.let { it.array().copyOf(it.position()) }
    }
}

/**
 * The secret values of [Store], each sealed under "s_<name>". Old values written in clear by earlier
 * versions are moved in on start: written sealed, read back and checked, and only then the clear copy is
 * removed (a failed move keeps the old copy, so no customer loses a saved account).
 */
class SecretStore(private val kv: Kv, private val box: SecureBox, private val names: List<String>) {

    /** A secret could not be opened (key lost or damaged data): the customer is asked to sign in again. */
    val signInAgain: Boolean get() = kv.get(RELOGIN) == "1"

    fun clearSignInAgain() = kv.remove(RELOGIN)

    init {
        if (box.ready) {
            if (box.lost) {
                // Sealed with a key that is gone: they cannot be opened by anyone; dropped, and the customer
                // signs in again. Clear copies not yet moved are kept and moved below.
                val hadAccount = kv.get(SEALED + "account") != null
                kv.keys().filter { it.startsWith(SEALED) }.forEach { kv.removeNow(it) }
                if (hadAccount && kv.get("account") == null) kv.putNow(RELOGIN, "1")
            }
            names.forEach { migrate(it) }
        }
    }

    private fun migrate(name: String) {
        val plain = kv.get(name) ?: return
        val sealedNow = kv.get(SEALED + name)
        if (sealedNow != null && box.open(sealedNow, name) != null) {
            // Moved before, and the clear copy was left behind: it goes now.
            kv.removeNow(name)
            return
        }
        val sealed = try {
            box.seal(plain, name)
        } catch (e: Exception) {
            return
        }
        if (!kv.putNow(SEALED + name, sealed)) return
        val back = kv.get(SEALED + name)?.let { box.open(it, name) }
        if (back == plain) kv.removeNow(name) else kv.removeNow(SEALED + name)
    }

    fun get(name: String): String? {
        val sealed = kv.get(SEALED + name)
        if (sealed != null && box.ready) {
            val v = box.open(sealed, name)
            if (v != null) return v
            // Damaged or from a lost key: never shown, never kept.
            kv.remove(SEALED + name)
            if (name == "account") kv.put(RELOGIN, "1")
        }
        // Not moved yet (or this TV's Keystore does not work): the earlier copy.
        return kv.get(name)
    }

    fun set(name: String, value: String?) {
        if (value == null) {
            kv.remove(SEALED + name)
            kv.remove(name)
            return
        }
        if (box.ready) {
            val sealed = runCatching { box.seal(value, name) }.getOrNull()
            if (sealed != null) {
                kv.put(SEALED + name, sealed)
                kv.remove(name)
                return
            }
        }
        // No working Keystore on this TV: kept as before rather than lost.
        kv.put(name, value)
    }

    companion object {
        const val SEALED = "s_"
        const val RELOGIN = "sec_relogin"
    }
}

/** Takes passwords and logins out of any text that may be shown or written (errors, logs). */
object Redact {
    private val query = Regex("(?i)\\b(username|password|user|pass|pwd|token)=([^&\\s#]+)")
    private val xtreamPath = Regex("(?i)/(live|movie|series|timeshift)/[^/\\s]+/[^/\\s]+/")
    private val userInfo = Regex("(?i)(https?://)[^/@\\s:]+:[^/@\\s]+@")

    fun text(s: String?): String = (s ?: "")
        .replace(query, "$1=***")
        .replace(xtreamPath, "/$1/***/***/")
        .replace(userInfo, "$1***@")

    fun of(e: Throwable?): String = text(e?.message)
}

package com.raja.tv.data

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import okio.ByteString.Companion.decodeBase64
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.Random
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** The TV's storage in memory; [refuse] makes writes fail (a full or broken storage). */
class MapKv : Kv {
    val map = LinkedHashMap<String, String>()
    var refuse = false
    override fun get(key: String) = map[key]
    override fun keys() = map.keys.toSet()
    override fun putNow(key: String, value: String): Boolean {
        if (refuse) return false
        map[key] = value
        return true
    }
    override fun removeNow(key: String): Boolean {
        if (refuse) return false
        map.remove(key)
        return true
    }
    override fun put(key: String, value: String) { if (!refuse) map[key] = value }
    override fun remove(key: String) { if (!refuse) map.remove(key) }
}

/** Stands for the Android Keystore: a key held outside the stored data, which can be lost or fail. */
class FakeWrap : KeyWrap {
    private var key: SecretKey? = null
    var flaky = false
    var broken = false
    fun lose() { key = null }

    private fun k(): SecretKey = key ?: KeyGenerator.getInstance("AES").apply { init(256) }.generateKey().also { key = it }

    override fun wrap(raw: ByteArray): ByteArray {
        if (broken) throw IllegalStateException("Keystore not working")
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, k())
        return c.iv + c.doFinal(raw)
    }

    override fun unwrap(blob: ByteArray): ByteArray {
        if (broken || flaky) throw IllegalStateException("Keystore busy")
        val kk = key ?: throw KeyGoneException("Key gone")
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, kk, GCMParameterSpec(128, blob, 0, 12))
        return try {
            c.doFinal(blob, 12, blob.size - 12)
        } catch (e: javax.crypto.AEADBadTagException) {
            throw KeyGoneException("Damaged")
        }
    }

    override fun reset() { key = null }
}

class SecureTest {
    private val names = listOf("account", "accounts", "mix_link", "resume")
    private val account = """{"kind":"xtream","server":"http://rajatv.xyz:80","user":"ali","pass":"S3cret!","m3u":"","panel":true}"""
    private val accounts = "[$account]"
    private val resume = """[{"key":"movie:1","url":"http://rajatv.xyz:80/movie/ali/S3cret!/1.mp4","pos":5}]"""

    // ------------------------------------------------------------------ encrypt / decrypt

    @Test
    fun sealsAndOpens() {
        val box = SecureBox(MapKv(), FakeWrap())
        assertTrue(box.ready)
        val s = box.seal(account, "account")
        assertTrue(s.startsWith("g1:"))
        assertFalse("no password in clear", s.contains("S3cret"))
        assertEquals(account, box.open(s, "account"))
        // A fresh IV every time.
        assertNotEquals(s, box.seal(account, "account"))
    }

    @Test
    fun refusesChangedOrMovedValues() {
        val box = SecureBox(MapKv(), FakeWrap())
        val s = box.seal("secret", "account")
        val b = s.toCharArray()
        b[10] = if (b[10] == 'A') 'B' else 'A'
        assertNull(box.open(String(b), "account"))
        assertNull("bound to its name", box.open(s, "accounts"))
        assertNull(box.open("not sealed", "account"))
        assertNull(box.open("g1:", "account"))
    }

    @Test
    fun dataKeyIsWrappedNotStoredInClear() {
        val kv = MapKv()
        val wrap = FakeWrap()
        SecureBox(kv, wrap)
        val rec = kv.get("sec_dek")!!
        // 12-byte IV + 32-byte key + 16-byte tag, base64.
        assertEquals(60, rec.decodeBase64()!!.size)
    }

    // ------------------------------------------------------------------ moving old values in

    @Test
    fun migratesClearValuesAndRemovesThemOnlyAfterCheck() {
        val kv = MapKv()
        kv.map["account"] = account
        kv.map["accounts"] = accounts
        kv.map["resume"] = resume
        kv.map["language"] = "ar"
        val s = SecretStore(kv, SecureBox(kv, FakeWrap()), names)
        // Clear copies gone, sealed ones present, nothing else touched.
        assertNull(kv.map["account"]); assertNull(kv.map["accounts"]); assertNull(kv.map["resume"])
        assertTrue(kv.map["s_account"]!!.startsWith("g1:"))
        assertEquals("ar", kv.map["language"])
        assertFalse(kv.map.values.any { it.contains("S3cret") })
        // Same values read back: no customer loses a saved account.
        assertEquals(account, s.get("account"))
        assertEquals(accounts, s.get("accounts"))
        assertEquals(resume, s.get("resume"))
        assertFalse(s.signInAgain)
    }

    @Test
    fun aFailedMoveKeepsTheOldCopy() {
        val kv = MapKv()
        kv.map["account"] = account
        val box = SecureBox(kv, FakeWrap())
        kv.refuse = true
        val s = SecretStore(kv, box, names)
        assertEquals("old copy kept", account, kv.map["account"])
        assertEquals(account, s.get("account"))
        // Next start, storage fine again: moved then.
        kv.refuse = false
        val s2 = SecretStore(kv, box, names)
        assertNull(kv.map["account"])
        assertEquals(account, s2.get("account"))
    }

    @Test
    fun aMoveLeftHalfDoneIsFinishedNextStart() {
        val kv = MapKv()
        val box = SecureBox(kv, FakeWrap())
        kv.map["s_account"] = box.seal(account, "account")
        kv.map["account"] = account // the clear copy was not removed (power cut)
        val s = SecretStore(kv, box, names)
        assertNull(kv.map["account"])
        assertEquals(account, s.get("account"))
    }

    // ------------------------------------------------------------------ app restart

    @Test
    fun opensAgainAfterRestart() {
        val kv = MapKv()
        val wrap = FakeWrap()
        val s1 = SecretStore(kv, SecureBox(kv, wrap), names)
        s1.set("account", account)
        s1.set("mix_link", account)
        // A new start: new objects, same storage and Keystore.
        val s2 = SecretStore(kv, SecureBox(kv, wrap), names)
        assertEquals(account, s2.get("account"))
        assertEquals(account, s2.get("mix_link"))
        s2.set("mix_link", null)
        assertNull(SecretStore(kv, SecureBox(kv, wrap), names).get("mix_link"))
    }

    // ------------------------------------------------------------------ lost key, damaged data

    @Test
    fun lostKeyAsksToSignInAgainWithoutCrashing() {
        val kv = MapKv()
        val wrap = FakeWrap()
        SecretStore(kv, SecureBox(kv, wrap), names).set("account", account)
        wrap.lose()
        val box = SecureBox(kv, wrap)
        assertTrue(box.lost)
        assertTrue(box.ready)
        val s = SecretStore(kv, box, names)
        assertNull("nothing shown", s.get("account"))
        assertTrue(s.signInAgain)
        assertFalse(kv.map.values.any { it.contains("S3cret") })
        // Signing in again works with the new key, and the request goes away.
        s.set("account", account)
        s.clearSignInAgain()
        val again = SecretStore(kv, SecureBox(kv, wrap), names)
        assertEquals(account, again.get("account"))
        assertFalse(again.signInAgain)
    }

    @Test
    fun damagedValueIsDroppedAndAsksToSignInAgain() {
        val kv = MapKv()
        val wrap = FakeWrap()
        val s = SecretStore(kv, SecureBox(kv, wrap), names)
        s.set("account", account)
        kv.map["s_account"] = kv.map["s_account"]!!.dropLast(6) + "AAAAAA"
        assertNull(s.get("account"))
        assertTrue(s.signInAgain)
        assertNull(kv.map["s_account"])
    }

    @Test
    fun damagedKeyRecordIsTreatedAsLost() {
        val kv = MapKv()
        val wrap = FakeWrap()
        SecretStore(kv, SecureBox(kv, wrap), names).set("account", account)
        kv.map["sec_dek"] = "!!!"
        val s = SecretStore(kv, SecureBox(kv, wrap), names)
        assertNull(s.get("account"))
        assertTrue(s.signInAgain)
    }

    @Test
    fun keystoreHiccupThrowsNothingAway() {
        val kv = MapKv()
        val wrap = FakeWrap()
        SecretStore(kv, SecureBox(kv, wrap), names).set("account", account)
        wrap.flaky = true
        val s = SecretStore(kv, SecureBox(kv, wrap), names)
        assertNull(s.get("account"))
        assertTrue("sealed copy kept", kv.map["s_account"] != null)
        assertFalse(s.signInAgain)
        // Next start, Keystore fine: the account is there.
        wrap.flaky = false
        assertEquals(account, SecretStore(kv, SecureBox(kv, wrap), names).get("account"))
    }

    @Test
    fun noWorkingKeystoreKeepsTheAppWorkingAsBefore() {
        val kv = MapKv()
        kv.map["account"] = account
        val wrap = FakeWrap().apply { broken = true }
        val box = SecureBox(kv, wrap)
        assertFalse(box.ready)
        val s = SecretStore(kv, box, names)
        assertEquals("not lost", account, s.get("account"))
        s.set("accounts", accounts)
        assertEquals(accounts, s.get("accounts"))
    }

    // ------------------------------------------------------------------ the catalogue file

    @Test
    fun catalogueFileRoundTripAndTamper() {
        val box = SecureBox(MapKv(), FakeWrap())
        val text = buildString { repeat(20_000) { append("CH\t$it\tChannel $it\t\t1\thttp://rajatv.xyz:80/live/ali/S3cret!/$it.ts\t\t$it\n") } }
        val out = ByteArrayOutputStream()
        box.sealStream(out, "catalog").bufferedWriter().use { it.write(text) }
        val bytes = out.toByteArray()
        assertFalse(String(bytes, Charsets.ISO_8859_1).contains("S3cret"))
        assertEquals(text, box.openStream(ByteArrayInputStream(bytes), "catalog").bufferedReader().readText())
        // A changed byte, a cut end, or another key: refused.
        val changed = bytes.copyOf().also { it[it.size / 2] = (it[it.size / 2] + 1).toByte() }
        expectIo { box.openStream(ByteArrayInputStream(changed), "catalog").readBytes() }
        val cut = bytes.copyOf(bytes.size - 70_000)
        expectIo { box.openStream(ByteArrayInputStream(cut), "catalog").readBytes() }
        val other = SecureBox(MapKv(), FakeWrap())
        expectIo { other.openStream(ByteArrayInputStream(bytes), "catalog").readBytes() }
    }

    @Test
    fun catalogueFileRandomSizes() {
        val box = SecureBox(MapKv(), FakeWrap())
        val r = Random(7)
        for (size in listOf(0, 1, 65_535, 65_536, 65_537, 200_000)) {
            val data = ByteArray(size).also { r.nextBytes(it) }
            val out = ByteArrayOutputStream()
            box.sealStream(out, "catalog").use { it.write(data) }
            assertArrayEquals("size $size", data, box.openStream(ByteArrayInputStream(out.toByteArray()), "catalog").readBytes())
        }
    }

    private fun expectIo(block: () -> Unit) {
        try {
            block()
            fail("expected a refusal")
        } catch (e: IOException) {
        } catch (e: javax.crypto.AEADBadTagException) {
        } catch (e: java.security.GeneralSecurityException) {
        }
    }

    // ------------------------------------------------------------------ nothing secret in messages

    @Test
    fun redactsLoginsFromMessages() {
        assertEquals("http://h:80/player_api.php?username=***&password=***&action=x",
            Redact.text("http://h:80/player_api.php?username=ali&password=S3cret!&action=x"))
        assertEquals("failed http://h/live/***/***/12.ts", Redact.text("failed http://h/live/ali/S3cret!/12.ts"))
        assertEquals("https://***@h/x", Redact.text("https://ali:S3cret@h/x"))
        assertEquals("HTTP 404", Redact.text("HTTP 404"))
        assertEquals("", Redact.of(null))
    }
}

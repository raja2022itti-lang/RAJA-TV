package com.raja.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import java.text.Collator
import java.util.Locale

/** How a list of films or series is ordered. SOURCE: as the subscription sends it. */
enum class Sort { SOURCE, NEW, OLD, AZ, ARABIC }

/** One spelling for matching and ordering: no "AR - " style tags, no Arabic marks, alef forms as one. */
internal fun sortName(name: String): String = name
    .replace(Regex("^\\s*(?:\\[[^]]*]|\\|[^|]*\\||[A-Za-z]{2,3}\\s*[-:|])\\s*"), "")
    .replace(Regex("[\\u064B-\\u065F\\u0670\\u0640]"), "")
    .replace(Regex("[أإآٱ]"), "ا").replace('ى', 'ي').replace('ة', 'ه')
    .trim()
    .lowercase(Locale.ROOT)

private val arabic = Regex("^[\\u0600-\\u06FF]")
private val latin = Regex("^[a-z0-9]")

/**
 * [items] filtered by [query] (inside the list, any part of the name) and ordered by [sort].
 * A→Z puts the English names first, أ→ي the Arabic ones first (each in its alphabet's order).
 */
fun <T> arrange(items: List<T>, name: (T) -> String, added: (T) -> Long, sort: Sort, query: String): List<T> {
    val q = sortName(query)
    val shown = if (q.isEmpty()) items else items.filter { q in sortName(name(it)) }
    return when (sort) {
        Sort.SOURCE -> shown
        Sort.NEW -> shown.sortedByDescending(added)
        Sort.OLD -> shown.sortedBy { added(it).takeIf { a -> a > 0 } ?: Long.MAX_VALUE }
        Sort.AZ, Sort.ARABIC -> {
            val ar = Collator.getInstance(Locale("ar"))
            val en = Collator.getInstance(Locale.ENGLISH)
            val keyed = shown.map { it to sortName(name(it)) }
            val (arabicNames, others) = keyed.partition { arabic.containsMatchIn(it.second) }
            val (latinNames, rest) = others.partition { latin.containsMatchIn(it.second) }
            val a = arabicNames.sortedWith { x, y -> ar.compare(x.second, y.second) }
            val l = latinNames.sortedWith { x, y -> en.compare(x.second, y.second) }
            (if (sort == Sort.AZ) l + a + rest else a + l + rest).map { it.first }
        }
    }
}

/** Above a grid of films or series: search inside the list, and the order. */
@Composable
fun ListTools(sort: Sort, onSort: (Sort) -> Unit, query: String, onQuery: (String) -> Unit, dated: Boolean) {
    var searching by remember { mutableStateOf(query.isNotEmpty()) }
    val box = remember { FocusRequester() }
    LaunchedEffect(searching) { if (searching && query.isEmpty()) runCatching { box.requestFocus() } }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (searching) {
            OutlinedTextField(
                value = query,
                onValueChange = onQuery,
                label = { Text(S.FindInList.t) },
                singleLine = true,
                colors = fieldColors(),
                modifier = Modifier
                    .width(260.dp)
                    .focusRequester(box)
            )
            Chip(S.FindClose.t, false) {
                onQuery("")
                searching = false
            }
        } else {
            Chip(S.FindOpen.t, false) { searching = true }
        }
        if (dated) {
            Chip(S.SortNew.t, sort == Sort.NEW) { onSort(if (sort == Sort.NEW) Sort.SOURCE else Sort.NEW) }
            Chip(S.SortOld.t, sort == Sort.OLD) { onSort(if (sort == Sort.OLD) Sort.SOURCE else Sort.OLD) }
        }
        Chip("A → Z", sort == Sort.AZ) { onSort(if (sort == Sort.AZ) Sort.SOURCE else Sort.AZ) }
        Chip("أ → ي", sort == Sort.ARABIC) { onSort(if (sort == Sort.ARABIC) Sort.SOURCE else Sort.ARABIC) }
    }
}

@Composable
private fun Chip(label: String, on: Boolean, onClick: () -> Unit) {
    Text(
        label,
        style = txt(14, true, if (on) K.OnAccent else K.Text),
        modifier = Modifier
            .tvClick(RoundedCornerShape(20.dp), lift = false, onClick = onClick)
            .background(if (on) K.Accent else K.Surface2)
            .padding(horizontal = 14.dp, vertical = 7.dp)
    )
}

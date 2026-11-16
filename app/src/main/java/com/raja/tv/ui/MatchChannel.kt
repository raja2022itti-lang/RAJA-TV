package com.raja.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.raja.tv.data.Channel
import com.raja.tv.data.Repo
import com.raja.tv.player.Commentary
import kotlinx.coroutines.delay

/**
 * «مباراة اليوم»: a channel of the app's own that plays one channel's picture with another channel's
 * commentary, the score clock over it. The two are chosen here once and kept (also after the app restarts).
 */
object MatchChannel {
    const val ID = "*match"
    const val URL = "raja:match"

    fun channel() = Channel(ID, S.MatchToday.t, APP_LOGO, "*", URL, null, 0)

    fun isIt(ch: Channel?) = ch?.url == URL

    /** The picture channel chosen (from this subscription's list), or null. */
    fun picture(): Channel? = Repo.store.matchPicture?.let { id -> Repo.catalog.value.channels.firstOrNull { it.id == id } }

    /** The commentary channel chosen, or null (the picture's own sound). */
    fun sound(): Channel? = Repo.store.matchSound

    private val SPORT = Regex("sport|bein|ssc|alkass|al kass|ad sport|abu dhabi|dubai sport|رياض|كأس|ثمانية|thmanyah|shahid sport|mbc action|espn|sky sport|tod|arena", RegexOption.IGNORE_CASE)

    /** Channels for the picture: sports channels first (those showing a match now from the guide on top). */
    fun pictureChoices(): List<Channel> {
        val c = Repo.catalog.value
        val cats = c.liveCats.associate { it.id to it.name }
        val sport = c.channels.filter { SPORT.containsMatchIn(it.name) || SPORT.containsMatchIn(cats[it.categoryId].orEmpty()) }
        val withNow = sport.map { it to Commentary.now(it) }
        return withNow.sortedByDescending { (_, n) -> n?.contains(Regex("\\s(v|vs|x|×|ضد|-)\\s", RegexOption.IGNORE_CASE)) == true }.map { it.first }.take(300)
    }
}

/** Categories to narrow a channel list, in a row the remote moves along: [null] is the first (suggested) choice. */
@Composable
fun CategoryChips(first: String, cats: List<com.raja.tv.data.Category>, selected: String?, onSelect: (String?) -> Unit) {
    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(vertical = 4.dp)) {
        item {
            Text(first, style = txt(13, true, if (selected == null) K.OnAccent else K.Text),
                modifier = Modifier.tvClick(RoundedCornerShape(16.dp), lift = false) { onSelect(null) }
                    .background(if (selected == null) K.Accent else K.Surface2).padding(horizontal = 12.dp, vertical = 6.dp))
        }
        items(cats.size) { i ->
            val c = cats[i]
            Text(c.name, style = txt(13, true, if (selected == c.id) K.OnAccent else K.Text), maxLines = 1,
                modifier = Modifier.tvClick(RoundedCornerShape(16.dp), lift = false) { onSelect(c.id) }
                    .background(if (selected == c.id) K.Accent else K.Surface2).padding(horizontal = 12.dp, vertical = 6.dp))
        }
    }
}

/** The first step: the channel whose picture is shown. */
@Composable
fun MatchPicturePicker(modifier: Modifier, onPick: (Channel) -> Unit) {
    // A category chosen above the list (null: the sports channels, suggested).
    var cat by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
    val cats = androidx.compose.runtime.remember {
        val hidden = Repo.hiddenCategoryIds(Repo.catalog.value.liveCats)
        Repo.catalog.value.liveCats.filter { it.id !in hidden }
    }
    val list by produceState<List<Channel>?>(null, cat) {
        value = runCatching {
            val c = cat
            if (c == null) MatchChannel.pictureChoices() else Repo.catalog.value.channels.filter { it.categoryId == c }
        }.getOrDefault(emptyList())
    }
    val focus = remember { FocusRequester() }
    LaunchedEffect(list) { repeat(5) { delay(120); runCatching { focus.requestFocus() } } }
    Column(modifier.background(Color(0xF0070708)).padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(S.MatchToday.t, style = txt(22, true, K.Accent))
        Text(S.MatchPickPicture.t, style = txt(17, true))
        Text(S.MatchPickPictureHint.t, style = txt(13, color = K.Text2))
        CategoryChips(S.MatchSports.t, cats, cat) { cat = it }
        val l = list
        when {
            l == null -> Text(S.Loading.t, style = txt(15, color = K.Text2))
            l.isEmpty() -> Text(S.MixNone.t, style = txt(15, color = K.Text2))
            else -> LazyColumn(contentPadding = PaddingValues(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(l, key = { _, ch -> ch.id }) { i, ch ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .then(if (i == 0) Modifier.focusRequester(focus) else Modifier)
                            .tvClick(RoundedCornerShape(12.dp), lift = false) { onPick(ch) }
                            .background(if (ch.id == Repo.store.matchPicture) Color(0xFF2A2410) else K.Surface)
                            .padding(horizontal = 14.dp, vertical = 9.dp)
                    ) {
                        Text(ch.name, style = txt(15, true), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Commentary.now(ch)?.let { Text(it, style = txt(12, color = K.Text2), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    }
                }
            }
        }
    }
}

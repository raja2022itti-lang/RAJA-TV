package com.raja.tv.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.raja.tv.data.Movie
import com.raja.tv.data.Show
import com.raja.tv.player.Play

sealed interface Screen {
    data object Login : Screen
    data object Splash : Screen
    data object Home : Screen
    data class MovieDetail(val movie: Movie) : Screen
    data class ShowDetail(val show: Show) : Screen
    data class Player(val play: Play) : Screen
}

/** The screens opened one over another; Back goes to the one before. */
class Nav(first: Screen) {
    private val stack = mutableStateListOf(first)

    val top: Screen get() = stack.last()
    val canGoBack: Boolean get() = stack.size > 1

    fun go(s: Screen) {
        stack.add(s)
    }

    fun back() {
        if (stack.size > 1) stack.removeAt(stack.lastIndex)
    }

    fun reset(s: Screen) {
        stack.clear()
        stack.add(s)
    }
}

val LocalNav = staticCompositionLocalOf<Nav> { error("No Nav") }

/** The main screen's choices, kept while a film or channel is open on top of it. */
class HomeState {
    var tab by mutableStateOf(Tab.LIVE)
    var liveCat by mutableStateOf(FAVORITES)
    var movieCat by mutableStateOf(ALL)
    var showCat by mutableStateOf(ALL)
    var guideCat by mutableStateOf(FAVORITES)
    var query by mutableStateOf("")

    companion object {
        const val ALL = "*all"
        const val FAVORITES = "*fav"
        const val RECENT = "*new"
    }
}

enum class Tab(val label: String, val icon: String) {
    HOME("الرئيسية", "⌂"),
    LIVE("مباشر", "◉"),
    MOVIES("أفلام", "▶"),
    SHOWS("مسلسلات", "▤"),
    GUIDE("دليل البرامج", "☰"),
    SEARCH("بحث", "⌕"),
    ACCOUNT("حسابي", "⚙")
}

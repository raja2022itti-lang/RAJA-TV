package com.raja.tv.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
    data object Channels : Screen
    data object Movies : Screen
    data object Series : Screen
    data object Settings : Screen
    data object Search : Screen
    data object AddUser : Screen
    data object Matches : Screen
    data object Downloads : Screen
    /** «ملعب الأربعة»: four matches on one screen. */
    data object Four : Screen
    data class Request(val kind: String, val title: String = "") : Screen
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

    /** A section of the top bar: opened over the home screen, so Back always leads home. */
    fun tab(s: Screen) {
        while (stack.size > 1) stack.removeAt(stack.lastIndex)
        if (s != stack[0]) stack.add(s)
    }

    fun reset(s: Screen) {
        stack.clear()
        stack.add(s)
    }
}

val LocalNav = staticCompositionLocalOf<Nav> { error("No Nav") }

/** The choices made on each screen, kept while a film or channel is open on top of it. */
class HomeState {
    /** Which bottom button had focus on the home screen (focus comes back to it). */
    var homeButton by mutableIntStateOf(0)

    /** The TV's home: the card opened last (its row, its place), to come back to it. */
    var homeRow by mutableStateOf<String?>(null)
    var homeCard by mutableIntStateOf(0)

    /** The TV's film and series grids: the title opened last. */
    var movieAt by mutableIntStateOf(-1)
    var showAt by mutableIntStateOf(-1)

    /** On a phone: which tab is open (الرئيسية, القنوات, أفلام, مسلسلات). */
    var phoneTab by mutableIntStateOf(0)

    var liveCat by mutableStateOf(ALL)
    /** Channels: false = categories with their channels; true = the list with the live preview. */
    var liveOpen by mutableStateOf(false)
    var liveIndex by mutableIntStateOf(0)

    var movieCat by mutableStateOf(ALL)
    var movieSort by mutableStateOf(Sort.SOURCE)
    var movieFind by mutableStateOf("")
    var showCat by mutableStateOf(ALL)
    var showSort by mutableStateOf(Sort.SOURCE)
    var showFind by mutableStateOf("")
    var query by mutableStateOf("")

    companion object {
        const val ALL = "*all"
        /** The app's own channels: «جدول المباريات» and «جديد الأفلام والمسلسلات». */
        const val RAJA = "*raja"
        const val FAVORITES = "*fav"
        const val RECENT = "*new"
        const val RESUME = "*resume"
        const val SEARCH = "*search"
        const val REQUEST = "*request"
    }
}

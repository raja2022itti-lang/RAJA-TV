package com.raja.tv.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

/** RAJA TV's colours: black with a yellow accent. */
object K {
    val Bg = Color(0xFF0A0A0C)
    val Surface = Color(0xFF171719)
    val Surface2 = Color(0xFF292725)
    val Accent = Color(0xFFFFD000)
    val OnAccent = Color(0xFF171300)
    val Text = Color(0xFFF2F4FA)
    val Text2 = Color(0xFFCBCBCB)
    val Text3 = Color(0xFF999999)
    val Live = Color(0xFFFF5470)
    val Gold = Color(0xFFFFC94A)
}

fun txt(size: Int, bold: Boolean = false, color: Color = K.Text) = TextStyle(
    fontSize = size.sp,
    fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
    color = color,
    lineHeight = (size * 1.4).sp
)

/** Pressable with the remote: an accent ring and a slight lift show the selected item. */
@Composable
fun Modifier.tvClick(shape: Shape, lift: Boolean = true, onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val scale by animateFloatAsState(if (focused && lift) 1.05f else 1f, animationSpec = tween(160), label = "focusScale")
    return this
        .graphicsLayer {
            val s = scale
            scaleX = s
            scaleY = s
        }
        .clip(shape)
        .border(BorderStroke(3.dp, if (focused) K.Accent else Color.Transparent), shape)
        .clickable(interactionSource = source, indication = null, onClick = onClick)
}

@Composable
fun Btn(label: String, primary: Boolean = false, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Text(
        label,
        style = txt(17, true, if (primary) K.OnAccent else K.Text),
        modifier = modifier
            .tvClick(RoundedCornerShape(14.dp), onClick = onClick)
            .background(if (primary) K.Accent else K.Surface2)
            .padding(horizontal = 22.dp, vertical = 11.dp)
    )
}

/** A picture from the web, or a plain box while there is none. */
@Composable
fun Picture(url: String?, modifier: Modifier, crop: Boolean = true) {
    Box(modifier.background(K.Surface2)) {
        if (!url.isNullOrBlank()) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = if (crop) ContentScale.Crop else ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/** A film or series poster with its name under it. */
@Composable
fun Poster(title: String, url: String?, note: String?, modifier: Modifier = Modifier, progress: Float? = null, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Column(modifier) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .tvClick(shape, onClick = onClick)
        ) {
            Picture(url, Modifier.fillMaxSize())
            if (title.isNotBlank() && url.isNullOrBlank()) {
                Text(
                    title,
                    style = txt(15, true),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(8.dp)
                )
            }
            if (note != null) {
                Text(
                    note,
                    style = txt(12, true, K.OnAccent),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(K.Gold)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
            if (progress != null) {
                Box(
                    Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0x66000000))
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(progress.coerceIn(0f, 1f))
                            .padding(vertical = 2.dp)
                            .background(K.Accent)
                    )
                }
            }
        }
        Text(
            title,
            style = txt(14, color = K.Text2),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp, start = 2.dp, end = 2.dp)
        )
    }
}

@Composable
fun Logo(url: String?, size: Dp) {
    Picture(
        url,
        Modifier
            .size(size)
            .clip(RoundedCornerShape(8.dp)),
        crop = false
    )
}

@Composable
fun Title(text: String, modifier: Modifier = Modifier) {
    Text(text, style = txt(22, true), modifier = modifier)
}

@Composable
fun Empty(text: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text, style = txt(18, color = K.Text2), textAlign = TextAlign.Center)
    }
}

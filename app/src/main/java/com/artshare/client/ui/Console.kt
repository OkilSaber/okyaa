package com.okyaa.client.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** `okyaa:~$ <command>` header line. */
@Composable
fun Prompt(command: String, modifier: Modifier = Modifier) {
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(color = Term.Green)) { append("okyaa:~$ ") }
            withStyle(SpanStyle(color = Term.Fg)) { append(command) }
        },
        fontFamily = FontFamily.Monospace,
        fontSize = 13.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

/** A keyboard-style action: `[m] magnet`. The primary one is green. */
@Composable
fun KeyButton(
    key: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    color: Color = if (primary) Term.Green else Term.Fg,
) {
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(color = if (primary) Term.Green else Term.Muted)) { append("[$key] ") }
            append(label)
        },
        color = color,
        fontFamily = FontFamily.Monospace,
        fontSize = 13.sp,
        maxLines = 1,
        modifier = modifier
            .border(1.dp, if (primary) Term.Green else Term.Line, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    )
}

/** A bare text link in console style. */
@Composable
fun TermLink(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = Term.Blue) {
    Text(
        text,
        color = color,
        fontFamily = FontFamily.Monospace,
        fontSize = 13.sp,
        modifier = modifier.clickable(onClick = onClick).padding(vertical = 4.dp),
    )
}

/** `── title ──` section rule. */
@Composable
fun SectionRule(title: String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(top = 20.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("── $title ", color = Term.Muted, fontFamily = FontFamily.Monospace, fontSize = 12.sp, maxLines = 1)
        HorizontalDivider(Modifier.weight(1f), color = Term.Line)
    }
}

/** Blinking block cursor after a word: the app's only loading indicator. */
@Composable
fun TermLoading(text: String = "chargement", modifier: Modifier = Modifier, fontSize: TextUnit = 13.sp) {
    val blink by rememberInfiniteTransition(label = "cursor").animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(530, easing = LinearEasing), RepeatMode.Reverse),
        label = "cursor",
    )
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text("$text ", color = Term.Muted, fontFamily = FontFamily.Monospace, fontSize = fontSize)
        Text("▌", color = Term.Green, fontFamily = FontFamily.Monospace, fontSize = fontSize, modifier = Modifier.alpha(blink))
    }
}

/** Green when well seeded, amber when fragile, red when dead. */
fun healthColor(seeders: Int?, leechers: Int?): Color = when {
    seeders == null -> Term.Muted
    seeders == 0 -> Term.Red
    seeders < (leechers ?: 0) || seeders < 3 -> Term.Amber
    else -> Term.Green
}

/** "1.9 GiB" -> "1.9G", "288.8 MiB" -> "289M": console-width sizes. */
fun compactSize(size: String?): String {
    if (size.isNullOrBlank()) return "—"
    val m = Regex("""([\d.,]+)\s*([KMGT]?)i?B""", RegexOption.IGNORE_CASE).find(size) ?: return size
    val n = m.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return size
    val unit = m.groupValues[2].uppercase().ifEmpty { "B" }
    val num = if (n >= 10) n.toLong().toString() else String.format(java.util.Locale.US, "%.1f", n)
    return num + unit
}

/** Full-screen message with an optional action, console style. */
@Composable
fun Message(text: String, action: String? = null, onAction: () -> Unit = {}) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(color = Term.Amber)) { append("! ") }
                append(text)
            },
            color = Term.Fg,
            fontFamily = FontFamily.Monospace,
            fontSize = 13.sp,
        )
        if (action != null) {
            Spacer(Modifier.height(16.dp))
            KeyButton("↵", action, onAction)
        }
    }
}

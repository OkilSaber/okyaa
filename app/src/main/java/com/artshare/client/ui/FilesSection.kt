package com.okyaa.client.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.okyaa.client.data.TorrentFile
import com.okyaa.client.data.TorrentInfo
import com.okyaa.client.data.formatBytes

private const val COLLAPSED_COUNT = 8

/** The .torrent's files, drawn as a `tree` listing. Hidden while loading (the top bar shows progress). */
@Composable
fun FilesSection(state: FilesState, onRetry: () -> Unit) {
    when (state) {
        FilesState.None, FilesState.Loading -> Unit
        is FilesState.Failed -> {
            SectionRule("fichiers")
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(color = Term.Amber)) { append("! ") }
                    append(state.message)
                },
                color = Term.Fg,
                fontSize = 12.sp,
            )
            Spacer(Modifier.height(8.dp))
            KeyButton("r", "réessayer", onRetry)
        }
        is FilesState.Ready -> FileTree(state.info)
    }
}

@Composable
private fun FileTree(info: TorrentInfo) {
    var expanded by rememberSaveable(info.name) { mutableStateOf(false) }
    val files = info.files
    val shown = if (expanded) files else files.take(COLLAPSED_COUNT)

    SectionRule("fichiers (${files.size}) · ${formatBytes(info.totalSize)}")

    // Root folder name for multi-file torrents, like `tree` prints it.
    if (files.size > 1 || files.firstOrNull()?.path?.size ?: 0 > 1) {
        Text("${info.name}/", color = Term.Blue, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    shown.forEachIndexed { i, f ->
        val last = i == shown.lastIndex && (expanded || files.size <= COLLAPSED_COUNT)
        FileLine(f, if (last) "└─ " else "├─ ")
    }
    if (files.size > COLLAPSED_COUNT) {
        TermLink(
            if (expanded) "└─ [-] réduire" else "└─ [+] ${files.size - COLLAPSED_COUNT} de plus",
            onClick = { expanded = !expanded },
            color = Term.Muted,
        )
    }

    val extras = listOfNotNull(
        if (info.pieceCount > 0) "${info.pieceCount} pièces × ${formatBytes(info.pieceLength)}" else null,
        info.createdBy,
        info.creationDate?.let {
            java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date(it * 1000))
        },
        info.trackers.size.takeIf { it > 0 }?.let { "$it trackers" },
    )
    if (extras.isNotEmpty()) {
        Text(extras.joinToString(" · "), color = Term.Muted, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
private fun FileLine(file: TorrentFile, branch: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.Top) {
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(color = Term.Muted)) { append(branch.replace(' ', '\u00A0')) }
                if (file.folder.isNotEmpty()) withStyle(SpanStyle(color = Term.Blue)) { append("${file.folder}/") }
                append(file.name)
            },
            color = Term.Fg,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            formatBytes(file.length),
            color = Term.Muted,
            fontSize = 12.sp,
            textAlign = TextAlign.End,
            modifier = Modifier.width(72.dp),
        )
    }
}

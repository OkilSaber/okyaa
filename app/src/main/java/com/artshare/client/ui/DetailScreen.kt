package com.okyaa.client.ui

import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.okyaa.client.data.Creation

@Composable
fun DetailScreen(vm: AppViewModel, onBack: () -> Unit, onUser: (String) -> Unit) {
    val state by vm.detail.collectAsStateWithLifecycle()
    val favorites by vm.prefs.favorites.collectAsStateWithLifecycle()
    val followed by vm.prefs.favoriteCreators.collectAsStateWithLifecycle()
    val files by vm.files.collectAsStateWithLifecycle()
    val ready = state as? DetailState.Ready
    val torrentUrl = ready?.creation?.torrent
    LaunchedEffect(torrentUrl) { vm.loadFiles(torrentUrl) }

    Column(Modifier.fillMaxSize().background(Term.Bg).safeDrawingPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 8.dp, end = 16.dp, top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TermLink(
                "[←]",
                onClick = onBack,
                color = Term.Fg,
                modifier = Modifier.padding(horizontal = 8.dp).semantics { contentDescription = "Retour" },
            )
            Prompt("show ${ready?.creation?.id ?: ""}", Modifier.weight(1f))
        }
        // One thin bar for both background loads: details and the .torrent file list.
        Box(Modifier.fillMaxWidth().height(2.dp)) {
            if (ready?.enriching == true || files is FilesState.Loading) {
                LinearProgressIndicator(
                    Modifier.fillMaxWidth().height(1.dp),
                    color = Term.Green,
                    trackColor = Color.Transparent,
                )
            }
        }

        when (val s = state) {
            DetailState.Loading -> TermLoading(modifier = Modifier.padding(16.dp))
            is DetailState.Failed -> Message(s.message, action = "retour", onAction = onBack)
            is DetailState.Ready -> DetailContent(
                c = s.creation,
                isFavorite = s.creation.id in favorites,
                onToggleFavorite = { vm.prefs.toggleFavorite(s.creation.id) },
                followed = followed,
                onToggleCreator = vm.prefs::toggleCreator,
                onUser = onUser,
                files = files,
                onRetryFiles = { vm.loadFiles(torrentUrl, force = true) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailContent(
    c: Creation,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    followed: Set<String>,
    onToggleCreator: (String) -> Unit,
    onUser: (String) -> Unit,
    files: FilesState,
    onRetryFiles: () -> Unit,
) {
    val context = LocalContext.current

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(
            buildAnnotatedString {
                // Non-breaking space: long titles without spaces must not leave the arrow alone.
                withStyle(SpanStyle(color = Term.Green)) { append("›\u00A0") }
                append(c.title)
            },
            color = Term.Fg,
            fontSize = 15.sp,
            lineHeight = 21.sp,
        )

        // Creator line: @name opens their list; [suivre] follows them.
        c.uploader?.let { user ->
            Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                TermLink("@$user", onClick = { onUser(user) })
                val isFollowed = user in followed
                TermLink(
                    if (isFollowed) " [★ suivi]" else " [☆ suivre]",
                    onClick = { onToggleCreator(user) },
                    color = if (isFollowed) Term.Green else Term.Muted,
                )
            }
        }
        c.time?.let { Text(it, color = Term.Muted, fontSize = 12.sp) }

        // Stats on one line, like `ls -l`.
        Text(
            buildAnnotatedString {
                stat("taille", compactSize(c.size), Term.Fg)
                stat("seeds", "${c.seeders ?: "-"}", healthColor(c.seeders, c.leechers))
                stat("leech", "${c.leechers ?: "-"}", Term.Fg)
                stat("dl", "${c.downloads ?: "-"}", Term.Fg)
            },
            fontSize = 13.sp,
            modifier = Modifier.padding(top = 12.dp),
        )

        Spacer(Modifier.height(16.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            c.magnet?.let { magnet -> KeyButton("m", "magnet", { openMagnet(context, magnet) }, primary = true) }
            if (c.torrent != null) KeyButton("t", ".torrent", { downloadTorrent(context, c) })
            val link = c.magnet ?: c.torrent
            if (link != null) {
                KeyButton("c", "copier", { copy(context, link) })
                KeyButton("s", "partager", { share(context, c.title, link) })
            }
            KeyButton(
                "*",
                if (isFavorite) "favori ★" else "favori",
                onToggleFavorite,
                color = if (isFavorite) Term.Green else Term.Fg,
            )
        }

        FilesSection(files, onRetry = onRetryFiles)

        c.description?.takeIf { it.isNotBlank() }?.let {
            SectionRule("description")
            MarkdownText(it, Modifier.fillMaxWidth())
        }

        // The server says "No information." when there is none.
        val info = c.information?.trim()?.takeIf { it.isNotEmpty() && !it.equals("No information.", ignoreCase = true) }
        if (info != null || c.infohash != null) {
            SectionRule("infos")
            info?.let {
                Text(buildAnnotatedString { label("info"); append(it) }, color = Term.Fg, fontSize = 12.sp)
            }
            c.infohash?.let {
                Text(buildAnnotatedString { label("hash"); append(it) }, color = Term.Fg, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

private fun AnnotatedString.Builder.stat(name: String, value: String, color: Color) {
    withStyle(SpanStyle(color = Term.Muted)) { append("$name\u00A0") }
    withStyle(SpanStyle(color = color)) { append(value) }
    append("   ")
}

private fun AnnotatedString.Builder.label(name: String) {
    withStyle(SpanStyle(color = Term.Muted)) { append("$name:\u00A0") }
}

private fun openMagnet(context: Context, magnet: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(magnet)))
    } catch (e: ActivityNotFoundException) {
        copy(context, magnet, toast = false)
        Toast.makeText(context, "Aucune appli torrent installée. Le lien magnet a été copié.", Toast.LENGTH_LONG).show()
    }
}

private fun downloadTorrent(context: Context, c: Creation) {
    val url = c.torrent ?: return
    val fileName = c.title.replace(Regex("[^\\p{L}\\p{N} ._-]"), "_").take(80) + ".torrent"
    try {
        val request = DownloadManager.Request(Uri.parse(url))
            .setTitle(c.title)
            .setMimeType("application/x-bittorrent")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
        (context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(request)
        Toast.makeText(context, "Téléchargement lancé dans Téléchargements", Toast.LENGTH_SHORT).show()
    } catch (e: Exception) {
        Toast.makeText(context, "Le téléchargement n'a pas pu démarrer. Réessayez.", Toast.LENGTH_LONG).show()
    }
}

private fun copy(context: Context, text: String, toast: Boolean = true) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("lien", text))
    if (toast) Toast.makeText(context, "Lien copié", Toast.LENGTH_SHORT).show()
}

private fun share(context: Context, title: String, link: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, "$title\n$link")
    }
    context.startActivity(Intent.createChooser(send, "Partager"))
}

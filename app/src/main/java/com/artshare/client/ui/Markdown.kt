package com.okyaa.client.ui

import android.content.Context
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.util.TypedValue
import android.widget.TextView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import io.noties.markwon.AbstractMarkwonPlugin
import io.noties.markwon.Markwon
import io.noties.markwon.MarkwonConfiguration
import io.noties.markwon.SoftBreakAddsNewLinePlugin
import io.noties.markwon.core.MarkwonTheme
import io.noties.markwon.ext.strikethrough.StrikethroughPlugin
import io.noties.markwon.ext.tables.TablePlugin
import io.noties.markwon.html.HtmlPlugin
import io.noties.markwon.image.AsyncDrawable
import io.noties.markwon.image.ImageSizeResolverDef
import io.noties.markwon.image.ImagesPlugin
import io.noties.markwon.image.network.OkHttpNetworkSchemeHandler
import io.noties.markwon.linkify.LinkifyPlugin

private fun buildMarkwon(context: Context, codeBackground: Int): Markwon =
    Markwon.builder(context)
        .usePlugin(HtmlPlugin.create())
        .usePlugin(ImagesPlugin.create { it.addSchemeHandler(OkHttpNetworkSchemeHandler.create()) })
        .usePlugin(LinkifyPlugin.create())
        .usePlugin(TablePlugin.create(context))
        .usePlugin(StrikethroughPlugin.create())
        // Like the website: a single newline is a line break.
        .usePlugin(SoftBreakAddsNewLinePlugin.create())
        .usePlugin(object : AbstractMarkwonPlugin() {
            override fun configureConfiguration(builder: MarkwonConfiguration.Builder) {
                builder.imageSizeResolver(DensityImageSizeResolver(context.resources.displayMetrics.density))
            }

            override fun configureTheme(builder: MarkwonTheme.Builder) {
                builder.codeBackgroundColor(codeBackground)
                    .codeBlockBackgroundColor(codeBackground)
                    .headingBreakHeight(0)
            }
        })
        .build()

/**
 * Sizes images in dp rather than raw pixels, so a 16 px favicon stays legible on a dense screen,
 * and shrinks anything wider than the text to fit.
 */
private class DensityImageSizeResolver(private val density: Float) : ImageSizeResolverDef() {
    override fun resolveImageSize(drawable: AsyncDrawable): Rect {
        if (drawable.imageSize != null) return super.resolveImageSize(drawable)
        val result = drawable.result
        val bitmap = (result as? BitmapDrawable)?.bitmap
        var w = ((bitmap?.width ?: result.intrinsicWidth) * density).toInt().coerceAtLeast(1)
        var h = ((bitmap?.height ?: result.intrinsicHeight) * density).toInt().coerceAtLeast(1)
        val max = drawable.lastKnownCanvasWidth
        if (max > 0 && w > max) {
            h = (h.toLong() * max / w).toInt()
            w = max
        }
        return Rect(0, 0, w, h)
    }
}

/** Renders a creation's Markdown description: headings, lists, links, tables, inline HTML and remote images. */
@Composable
fun MarkdownText(markdown: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val textColor = Term.Fg.toArgb()
    val linkColor = Term.Blue.toArgb()
    val codeBg = Term.Panel.toArgb()
    val markwon = remember(context, codeBg) { buildMarkwon(context, codeBg) }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            TextView(ctx).apply {
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                typeface = Typeface.MONOSPACE
                setLineSpacing(0f, 1.2f)
            }
        },
        update = { tv ->
            tv.setTextColor(textColor)
            tv.setLinkTextColor(linkColor)
            if (tv.tag != markdown) {
                tv.tag = markdown
                markwon.setMarkdown(tv, markdown)
            }
        },
    )
}

package com.umkt.ucopy.ui.extras

import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import com.umkt.ucopy.R
import com.umkt.ucopy.model.Clip
import com.umkt.ucopy.ui.state.ClipViewModel
import io.noties.markwon.AbstractMarkwonPlugin
import io.noties.markwon.LinkResolver
import io.noties.markwon.LinkResolverDef
import io.noties.markwon.MarkwonConfiguration
import io.noties.markwon.MarkwonPlugin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object NoteLinks {
    private const val PREFIX = "ucopy://note/"

    @Volatile
    var opener: ((String) -> Unit)? = null

    fun markdown(title: String, id: String): String {
        val clean = title.replace("[", "(").replace("]", ")").replace("\n", " ").trim()
        return "[" + clean.ifEmpty { "Note" } + "](" + PREFIX + id + ")"
    }

    fun idOf(link: String): String? =
        if (link.startsWith(PREFIX)) link.removePrefix(PREFIX).takeIf { it.isNotBlank() } else null

    fun plugin(): MarkwonPlugin = object : AbstractMarkwonPlugin() {
        override fun configureConfiguration(builder: MarkwonConfiguration.Builder) {
            val fallback = LinkResolverDef()
            builder.linkResolver(object : LinkResolver {
                override fun resolve(view: View, link: String) {
                    if (link.startsWith(NoteFiles.PREFIX)) {
                        NoteFiles.open(view.context, link.removePrefix(NoteFiles.PREFIX))
                        return
                    }
                    val id = idOf(link)
                    val open = opener
                    if (id != null && open != null) open(id) else if (id == null) fallback.resolve(view, link)
                }
            })
        }
    }

    fun label(clip: Clip): String {
        if (Vault.isSealed(clip.content) || clip.content == Vault.MASK) return Vault.MASK
        if (clip.title.isNotBlank()) return clip.title.trim()
        val first = clip.content.lineSequence().map { it.trim().trimStart('#', ' ') }.firstOrNull { it.isNotEmpty() }
        return first?.take(40) ?: "Note"
    }
}

@Composable
fun NoteLinksHost(viewModel: ClipViewModel, onOpen: (Clip?) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val latestOpen = rememberUpdatedState(onOpen)
    DisposableEffect(viewModel) {
        NoteLinks.opener = { id ->
            val target = viewModel.findItem(id)
            if (target == null) {
                Toast.makeText(context, R.string.note_link_missing, Toast.LENGTH_SHORT).show()
            } else {
                scope.launch {
                    latestOpen.value(null)
                    delay(300)
                    latestOpen.value(target)
                }
            }
        }
        onDispose { NoteLinks.opener = null }
    }
}

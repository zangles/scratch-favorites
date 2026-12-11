package io.github.zangles.scratchfavorites

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.openapi.components.service
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.util.messages.Topic

/**
 * Application-level list of favorite scratch files: the same in every project.
 * Stored in options/scratchFavorites.xml in the IDE config directory.
 */
@Service(Service.Level.APP)
@State(name = "ScratchFavorites", storages = [Storage("scratchFavorites.xml")])
class ScratchFavoritesService : PersistentStateComponent<ScratchFavoritesService.FavoritesState> {

    class FavoritesState {
        var urls: MutableList<String> = mutableListOf()
    }

    fun interface Listener {
        fun favoritesChanged()
    }

    private var state = FavoritesState()

    override fun getState(): FavoritesState = state

    override fun loadState(loaded: FavoritesState) {
        state = loaded
        fireChanged()
    }

    val urls: List<String>
        get() = state.urls.toList()

    fun isFavorite(file: VirtualFile): Boolean = file.url in state.urls

    fun toggle(file: VirtualFile) {
        if (!state.urls.remove(file.url)) {
            state.urls.add(file.url)
        }
        fireChanged()
    }

    fun remove(url: String) {
        if (state.urls.remove(url)) fireChanged()
    }

    fun move(url: String, delta: Int) {
        val from = state.urls.indexOf(url)
        val to = from + delta
        if (from < 0 || to !in state.urls.indices) return
        state.urls.add(to, state.urls.removeAt(from))
        fireChanged()
    }

    /** A file or folder was renamed or moved: update the affected URLs. */
    fun replacePrefix(oldUrl: String, newUrl: String) {
        var changed = false
        state.urls.replaceAll { url ->
            when {
                url == oldUrl -> newUrl.also { changed = true }
                url.startsWith("$oldUrl/") -> (newUrl + url.removePrefix(oldUrl)).also { changed = true }
                else -> url
            }
        }
        if (changed) fireChanged()
    }

    /** A file or folder was deleted: drop the favorites it contained. */
    fun removePrefix(deletedUrl: String) {
        if (state.urls.removeAll { it == deletedUrl || it.startsWith("$deletedUrl/") }) fireChanged()
    }

    private fun fireChanged() {
        ApplicationManager.getApplication().messageBus.syncPublisher(TOPIC).favoritesChanged()
    }

    companion object {
        @JvmField
        @Topic.AppLevel
        val TOPIC: Topic<Listener> = Topic.create("Scratch favorites changed", Listener::class.java)

        fun getInstance(): ScratchFavoritesService = service()
    }
}

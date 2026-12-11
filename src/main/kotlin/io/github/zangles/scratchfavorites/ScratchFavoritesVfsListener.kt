package io.github.zangles.scratchfavorites

import com.intellij.openapi.vfs.VfsUtilCore
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.openapi.vfs.newvfs.BulkFileListener
import com.intellij.openapi.vfs.newvfs.events.VFileDeleteEvent
import com.intellij.openapi.vfs.newvfs.events.VFileEvent
import com.intellij.openapi.vfs.newvfs.events.VFileMoveEvent
import com.intellij.openapi.vfs.newvfs.events.VFilePropertyChangeEvent

/** Keeps the list up to date when a scratch file is renamed, moved or deleted. */
class ScratchFavoritesVfsListener : BulkFileListener {

    override fun after(events: List<VFileEvent>) {
        val service = ScratchFavoritesService.getInstance()
        if (service.urls.isEmpty()) return

        for (event in events) {
            when (event) {
                is VFileDeleteEvent -> service.removePrefix(url(event.path))
                is VFileMoveEvent -> service.replacePrefix(url(event.oldPath), url(event.newPath))
                is VFilePropertyChangeEvent ->
                    if (event.propertyName == VirtualFile.PROP_NAME) {
                        service.replacePrefix(url(event.oldPath), url(event.newPath))
                    }
            }
        }
    }

    private fun url(path: String): String = VfsUtilCore.pathToUrl(path)
}

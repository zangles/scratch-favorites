package io.github.zangles.scratchfavorites

import com.intellij.ide.scratch.ScratchUtil
import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.project.DumbAwareAction
import com.intellij.openapi.vfs.VirtualFile

/** "Add to / Remove from Scratch Favorites" in the context menu of a scratch file. */
class ToggleScratchFavoriteAction : DumbAwareAction() {

    override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.BGT

    override fun update(e: AnActionEvent) {
        val file = scratchFile(e)
        e.presentation.isEnabledAndVisible = file != null
        if (file != null) {
            e.presentation.text = ScratchFavoritesBundle.message(
                if (ScratchFavoritesService.getInstance().isFavorite(file)) "action.toggle.remove"
                else "action.toggle.add"
            )
        }
    }

    override fun actionPerformed(e: AnActionEvent) {
        val file = scratchFile(e) ?: return
        ScratchFavoritesService.getInstance().toggle(file)
    }

    private fun scratchFile(e: AnActionEvent): VirtualFile? {
        val file = e.getData(CommonDataKeys.VIRTUAL_FILE) ?: return null
        return file.takeIf { !it.isDirectory && ScratchUtil.isScratch(it) }
    }
}

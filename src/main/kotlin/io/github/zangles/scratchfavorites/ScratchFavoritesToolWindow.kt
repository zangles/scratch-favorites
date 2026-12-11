package io.github.zangles.scratchfavorites

import com.intellij.icons.AllIcons
import com.intellij.ide.scratch.ScratchFileService
import com.intellij.ide.scratch.ScratchRootType
import com.intellij.openapi.Disposable
import com.intellij.openapi.actionSystem.ActionManager
import com.intellij.openapi.actionSystem.ActionPlaces
import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.DefaultActionGroup
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.fileEditor.OpenFileDescriptor
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.project.DumbAwareAction
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.SimpleToolWindowPanel
import com.intellij.openapi.util.io.FileUtil
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.openapi.vfs.VirtualFileManager
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowFactory
import com.intellij.ui.CollectionListModel
import com.intellij.ui.ColoredListCellRenderer
import com.intellij.ui.PopupHandler
import com.intellij.ui.ScrollPaneFactory
import com.intellij.ui.SimpleTextAttributes
import com.intellij.ui.components.JBList
import com.intellij.ui.content.ContentFactory
import com.intellij.util.IconUtil
import org.jetbrains.annotations.Nls
import java.awt.event.KeyAdapter
import java.awt.event.KeyEvent
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import javax.swing.Icon
import javax.swing.JList
import javax.swing.ListSelectionModel
import javax.swing.SwingUtilities

class ScratchFavoritesToolWindowFactory : ToolWindowFactory, DumbAware {
    override fun createToolWindowContent(project: Project, toolWindow: ToolWindow) {
        val panel = ScratchFavoritesPanel(project, toolWindow.disposable)
        val content = ContentFactory.getInstance().createContent(panel, null, false)
        toolWindow.contentManager.addContent(content)
    }
}

private class ScratchFavoritesPanel(
    private val project: Project,
    parentDisposable: Disposable,
) : SimpleToolWindowPanel(true, true) {

    private val model = CollectionListModel<VirtualFile>()
    private val list = JBList(model)

    init {
        list.selectionMode = ListSelectionModel.SINGLE_SELECTION
        list.cellRenderer = FavoriteRenderer()
        list.emptyText.text = ScratchFavoritesBundle.message("toolwindow.empty.text")
        list.emptyText.appendSecondaryText(
            ScratchFavoritesBundle.message("toolwindow.empty.hint"),
            SimpleTextAttributes.GRAYED_ATTRIBUTES,
            null,
        )

        // A single click opens the scratch file; so does Enter.
        list.addMouseListener(object : MouseAdapter() {
            override fun mouseClicked(e: MouseEvent) {
                if (!SwingUtilities.isLeftMouseButton(e) || e.clickCount != 1) return
                val index = list.locationToIndex(e.point)
                if (index >= 0 && list.getCellBounds(index, index)?.contains(e.point) == true) {
                    open(model.getElementAt(index))
                }
            }
        })
        list.addKeyListener(object : KeyAdapter() {
            override fun keyPressed(e: KeyEvent) {
                when (e.keyCode) {
                    KeyEvent.VK_ENTER -> list.selectedValue?.let { open(it) }
                    KeyEvent.VK_DELETE -> list.selectedValue?.let { ScratchFavoritesService.getInstance().remove(it.url) }
                }
            }
        })

        val actions = DefaultActionGroup(
            MoveAction(ScratchFavoritesBundle.message("toolwindow.action.moveUp"), AllIcons.Actions.MoveUp, -1),
            MoveAction(ScratchFavoritesBundle.message("toolwindow.action.moveDown"), AllIcons.Actions.MoveDown, +1),
            RemoveAction(),
        )
        val toolbar = ActionManager.getInstance().createActionToolbar("ScratchFavoritesToolbar", actions, true)
        toolbar.targetComponent = list
        setToolbar(toolbar.component)
        setContent(ScrollPaneFactory.createScrollPane(list, true))
        PopupHandler.installPopupMenu(list, actions, ActionPlaces.POPUP)

        // Refresh on changes (from this or any other project) while the panel exists.
        ApplicationManager.getApplication().messageBus
            .connect(parentDisposable)
            .subscribe(ScratchFavoritesService.TOPIC, ScratchFavoritesService.Listener { refresh() })
        refresh()
    }

    private fun refresh() {
        val selected = list.selectedValue
        val files = ScratchFavoritesService.getInstance().urls
            .mapNotNull { VirtualFileManager.getInstance().findFileByUrl(it) }
            .filter { it.isValid }
        model.replaceAll(files)
        if (selected != null) list.setSelectedValue(selected, true)
    }

    private fun open(file: VirtualFile) {
        if (file.isValid) OpenFileDescriptor(project, file).navigate(true)
    }

    private inner class MoveAction(@Nls text: String, icon: Icon, private val delta: Int) :
        DumbAwareAction(text, null, icon) {
        override fun getActionUpdateThread() = ActionUpdateThread.EDT

        override fun update(e: AnActionEvent) {
            val index = list.selectedIndex
            e.presentation.isEnabled = index >= 0 && (index + delta) in 0 until model.size
        }

        override fun actionPerformed(e: AnActionEvent) {
            val file = list.selectedValue ?: return
            ScratchFavoritesService.getInstance().move(file.url, delta)
            list.setSelectedValue(file, true)
        }
    }

    private inner class RemoveAction :
        DumbAwareAction(ScratchFavoritesBundle.message("toolwindow.action.remove"), null, AllIcons.General.Remove) {
        override fun getActionUpdateThread() = ActionUpdateThread.EDT

        override fun update(e: AnActionEvent) {
            e.presentation.isEnabled = list.selectedValue != null
        }

        override fun actionPerformed(e: AnActionEvent) {
            list.selectedValue?.let { ScratchFavoritesService.getInstance().remove(it.url) }
        }
    }

    private inner class FavoriteRenderer : ColoredListCellRenderer<VirtualFile>() {
        override fun customizeCellRenderer(
            list: JList<out VirtualFile>,
            value: VirtualFile,
            index: Int,
            selected: Boolean,
            hasFocus: Boolean,
        ) {
            icon = IconUtil.getIcon(value, 0, project)
            append(value.name)
            folderLabel(value)?.let { append("  $it", SimpleTextAttributes.GRAYED_ATTRIBUTES) }
            toolTipText = value.presentableUrl
        }

        /** Subfolder inside the scratches root, if the file is not at the top level. */
        private fun folderLabel(file: VirtualFile): String? {
            val parent = file.parent ?: return null
            val root = FileUtil.toSystemIndependentName(
                ScratchFileService.getInstance().getRootPath(ScratchRootType.getInstance())
            )
            return when {
                FileUtil.pathsEqual(parent.path, root) -> null
                FileUtil.isAncestor(root, parent.path, true) -> FileUtil.getRelativePath(root, parent.path, '/')
                else -> parent.name // consoles or other scratch roots
            }
        }
    }
}

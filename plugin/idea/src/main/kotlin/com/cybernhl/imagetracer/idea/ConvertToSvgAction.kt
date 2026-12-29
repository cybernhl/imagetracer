package com.cybernhl.imagetracer.idea

import com.intellij.notification.NotificationGroupManager
import com.intellij.notification.NotificationType
import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.progress.ProgressIndicator
import com.intellij.openapi.progress.Task
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.vfs.LocalFileSystem
import java.io.File

/**
 * Project view 右鍵 / Tools 選單：把選取的點陣圖轉成同目錄的 .svg。
 * 只依賴 com.intellij.modules.platform，因此 IntelliJ IDEA 與
 * Android Studio 都能用。
 */
class ConvertToSvgAction : AnAction(), DumbAware {

    override fun getActionUpdateThread(): ActionUpdateThread =
        ActionUpdateThread.BGT

    override fun update(e: AnActionEvent) {
        val files = e.getData(CommonDataKeys.VIRTUAL_FILE_ARRAY)
        val enabled = files?.any {
            !it.isDirectory && ImageFileConverter.isSupported(it.name)
        } == true
        e.presentation.isEnabledAndVisible = enabled
    }

    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return
        val files = e.getData(CommonDataKeys.VIRTUAL_FILE_ARRAY)
            ?.filter { !it.isDirectory && ImageFileConverter.isSupported(it.name) }
            .orEmpty()
        if (files.isEmpty()) return

        val dialog = ConvertOptionsDialog(
            project,
            if (files.size == 1) files[0].name else "${files.size} images"
        )
        if (!dialog.showAndGet()) return
        val options = dialog.tracingOptions()
        val formats = dialog.formats()
        val keepSvg = dialog.keepSvg()
        val outDir = dialog.outDir().takeIf { it.isNotEmpty() }?.let { File(it) }
        val packageName = dialog.packageName()

        object : Task.Backgroundable(project, "ImageTracer: converting images", false) {
            override fun run(indicator: ProgressIndicator) {
                val done = mutableListOf<String>()
                val failed = mutableListOf<String>()
                for ((index, virtualFile) in files.withIndex()) {
                    indicator.fraction = index.toDouble() / files.size
                    indicator.text = virtualFile.name
                    try {
                        val outputs = ImageFileConverter.convertFile(
                            File(virtualFile.path), options, formats,
                            outDir, keepSvg, packageName
                        )
                        for (output in outputs) {
                            LocalFileSystem.getInstance()
                                .refreshAndFindFileByIoFile(output)
                            done.add(output.name)
                        }
                    } catch (ex: Exception) {
                        failed.add("${virtualFile.name}: ${ex.message}")
                    }
                }
                val group = NotificationGroupManager.getInstance()
                    .getNotificationGroup("ImageTracer")
                if (done.isNotEmpty()) {
                    group.createNotification(
                        "ImageTracer",
                        "Created ${done.joinToString(", ")}",
                        NotificationType.INFORMATION
                    ).notify(project)
                }
                if (failed.isNotEmpty()) {
                    group.createNotification(
                        "ImageTracer failed",
                        failed.joinToString("\n"),
                        NotificationType.ERROR
                    ).notify(project)
                }
            }
        }.queue()
    }
}

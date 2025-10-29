package com.example.stringsearcherintellijplugin

import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowFactory
import com.intellij.ui.content.ContentFactory

class StringSearchToolWindowFactory : ToolWindowFactory {
    override fun createToolWindowContent(project: Project, toolWindow: ToolWindow) {
        val searchPanel = StringSearchPanel()
        val content = ContentFactory.getInstance().createContent(searchPanel, "", false)
        toolWindow.contentManager.addContent(content)
    }
}

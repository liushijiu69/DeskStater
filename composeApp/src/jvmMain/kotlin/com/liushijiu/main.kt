package com.liushijiu

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.liushijiu.manager.TaskManager
import com.liushijiu.ui.App
import mu.KotlinLogging

private val logger = KotlinLogging.logger {}

fun main() = application {
    Thread.currentThread().name = "UI线程"
    logger.info("启动UI线程")

    Window(
        onCloseRequest = {
            TaskManager.shutdown()
            logger.info("UI线程关闭")
            exitApplication()
        },
        title = "测试",
    ) {
        App()
    }
}

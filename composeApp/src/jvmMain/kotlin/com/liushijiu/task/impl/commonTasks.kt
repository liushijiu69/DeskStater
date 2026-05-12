package com.liushijiu.task.impl

import com.liushijiu.manager.AppKeys
import com.liushijiu.manager.StateManager
import com.liushijiu.manager.TaskManager
import mu.KotlinLogging

private val logger = KotlinLogging.logger {}

fun task1() = TaskManager.submit {
    try {
        StateManager.update<Int>(AppKeys.count) { it + 1 }
        logger.info("状态[count]已更新")
    } catch (e: Exception) {
        logger.info("任务执行中出现错误:${e.message}\n${e}")
    }
}
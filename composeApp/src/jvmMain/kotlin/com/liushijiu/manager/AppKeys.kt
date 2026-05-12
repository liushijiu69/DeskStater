package com.liushijiu.manager

/**
 * 全局状态键集中定义。
 *
 * 所有通过 [StateManager] 管理的状态 key 在此统一声明，
 * 避免裸字符串拼写错误，便于全局搜索和重构。
 */
object AppKeys {
    val showContent = StateKey("showContent")
    val count = StateKey("count")
}

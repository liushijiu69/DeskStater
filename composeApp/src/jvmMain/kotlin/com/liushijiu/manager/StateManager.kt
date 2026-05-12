package com.liushijiu.manager

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import java.util.concurrent.ConcurrentHashMap

/**
 * 全局状态注册中心（单例），提供跨组件的 Compose 状态管理。
 *
 * 基于 [ConcurrentHashMap] 存储键值对，每个值由 Compose 的 [MutableState] 包装，
 * 支持 Compose 的读追踪重组机制。
 *
 * ## 使用示例
 * ```kotlin
 * // 注册并观察状态（Composable 中）
 * val count by StateManager.observe(AppKeys.count) { 0 }
 *
 * // 非 UI 环境初始化状态
 * StateManager.init(AppKeys.count) { 0 }
 *
 * // 更新状态（任意线程，it 为当前值）
 * StateManager.update(AppKeys.count) { it + 1 }
 *
 * // 读取当前值（不触发重组）
 * val value = StateManager.get<Int>(AppKeys.count)
 * ```
 */
object StateManager {

    /** 状态容器：key → Compose [MutableState]，线程安全 */
    @PublishedApi
    internal val states = ConcurrentHashMap<String, MutableState<Any>>()

    /**
     * 注册并观察指定 key 的状态。
     *
     * 如果 key 已存在则返回已有状态（[default] 不会被调用）；
     * 如果 key 不存在则用 [default] 的返回值创建新状态并注册。
     *
     * 此方法应在 Composable 函数中调用，以建立 Compose 重组依赖追踪。
     *
     * @param T       状态值的类型
     * @param key     状态唯一标识
     * @param default 默认值的延迟初始化函数（仅首次未注册时调用）
     * @return Compose 可观察的 [MutableState]，支持 `by` 委托读和 `.value` 写
     *
     * ## 示例
     * ```kotlin
     * val text by StateManager.observe(AppKeys.greeting) { "你好" }
     * ```
     */
    fun <T> observe(key: StateKey, default: () -> T): MutableState<T> {
        @Suppress("UNCHECKED_CAST")
        return states.getOrPut(key.key) { mutableStateOf(default() as Any) } as MutableState<T>
    }

    /**
     * 在非 Composable 环境初始化状态。
     *
     * 与 [observe] 的区别在于：
     * - [init] 可在任意线程调用（UI 或后台均可）
     * - [init] 不建立 Compose 重组追踪（但之后通过 [observe] 读取同一 key 时会自动建立）
     * - 如果 key 已存在，[default] 不会被调用，现有值保持不变
     *
     * 典型用途：在 Composable 挂载前为状态设置初始值。
     *
     * @param T       状态值的类型
     * @param key     状态唯一标识
     * @param default 默认值的延迟初始化函数（仅首次未注册时调用）
     *
     * ## 示例
     * ```kotlin
     * // 在 main() 或后台任务中
     * StateManager.init(AppKeys.config) { Config("localhost", 8080) }
     * ```
     */
    fun <T> init(key: StateKey, default: () -> T) {
        states.putIfAbsent(key.key, mutableStateOf(default() as Any))
    }

    /**
     * 更新指定 key 的状态值。
     *
     * key 必须已通过 [observe] 或 [init] 注册过，否则抛出 [IllegalStateException]。
     * 更新后会触发依赖了该 key 的所有 Composable 重组。
     *
     * lambda 接收当前值作为 `it`，返回值作为新的状态值。
     *
     * @param T     状态值的类型
     * @param key   状态唯一标识
     * @param value 变换函数：接收当前值，返回新值
     * @throws IllegalStateException key 尚未注册
     *
     * ## 示例
     * ```kotlin
     * // 递增
     * StateManager.update(AppKeys.count) { it + 1 }
     *
     * // 完全不关心旧值
     * StateManager.update(AppKeys.text) { "新值" }
     * ```
     */
    @Suppress("UNCHECKED_CAST")
    inline fun <reified T> update(key: StateKey, crossinline value: (T) -> T) {
        val state = states[key.key]
            ?: throw IllegalStateException("Key '${key.key}' not observed. Call observe() or init() first.")
        val s = state as MutableState<T>
        s.value = value(s.value)
    }

    /**
     * 获取指定 key 当前存储的值，不触发 Compose 重组。
     *
     * 适用于需要读取当前值的非 Composable 场景（如服务层、定时任务）。
     * 如果 key 未注册，返回 `null`。
     *
     * @param T  状态值的类型
     * @param key 状态唯一标识
     * @return 当前存储的值，未注册时返回 `null`
     *
     * ## 示例
     * ```kotlin
     * val count = StateManager.get<Int>(AppKeys.count) ?: 0
     * ```
     */
    @Suppress("UNCHECKED_CAST")
    fun <T> get(key: StateKey): T? {
        return states[key.key]?.value as? T
    }

    /**
     * 判断指定 key 是否已注册。
     *
     * @param key 状态唯一标识
     * @return `true` 如果 key 已注册
     */
    fun contain(key: StateKey) = states.containsKey(key.key)

    /**
     * 清空所有已注册的状态。
     *
     * 调用后所有之前通过 [observe] 返回的 [MutableState] 实例将变为游离状态，
     * [update] 调用会抛出异常，需重新 [observe] 或 [init]。
     */
    fun clear() = states.clear()
}

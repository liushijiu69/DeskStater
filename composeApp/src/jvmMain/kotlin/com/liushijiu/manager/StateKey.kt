package com.liushijiu.manager

/**
 * 类型安全的状态键，代替裸 [String]。
 *
 * 值为不可变类型（[value class]），编译器会自动内联，运行时无额外开销。
 * 建议在业务模块中集中定义，如：
 * ```kotlin
 * object AppKeys {
 *     val count = StateKey("count")
 *     val config = StateKey("config")
 * }
 * ```
 */
@JvmInline
value class StateKey(val key: String)

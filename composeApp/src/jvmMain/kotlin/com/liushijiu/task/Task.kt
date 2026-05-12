package com.liushijiu.task

/**
 * 任务接口（函数式接口）。
 *
 * 定义了一个可被 [TaskManager][com.liushijiu.manager.TaskManager] 调度执行的任务单元。
 * 作为 [fun interface]，支持 SAM（Single Abstract Method）转换，可直接用 lambda 创建实例。
 *
 * 根据 [getIntervalMs] 的返回值决定任务类型：
 * - **< 0** — 单次任务，执行一次 [run] 后自动结束
 * - **>= 0** — 循环任务，每隔 [getIntervalMs] 毫秒重复执行 [run]，直到被取消或 [cycleStop] 返回 true
 *
 * ## 使用示例
 * ```kotlin
 * // 1. SAM 方式（单次任务，默认 key 为空）
 * TaskManager.submit(Task { println("hello") })
 *
 * // 2. 工厂函数
 * TaskManager.submit(Task.simpleTask("heartbeat", 1000L) { sendHeartbeat() })
 *
 * // 3. 完整实现
 * object CleanupTask : Task {
 *     override fun getKey() = "cleanup"
 *     override fun run() { /* ... */ }
 *     override fun finally() { /* 释放资源 */ }
 * }
 * ```
 */
fun interface Task {

    /**
     * 返回任务的唯一标识 key。
     *
     * 用于跟踪、查询和取消任务。默认返回空字符串。
     * 若需通过 [cancel][com.liushijiu.manager.TaskManager.cancel] 取消任务，应返回非空唯一值。
     *
     * @return 任务标识 key，默认 ""
     */
    fun getKey() = ""

    /**
     * 返回任务的执行间隔（毫秒）。
     *
     * - **< 0** — 单次任务，[run] 执行一次后结束
     * - **>= 0** — 循环任务，每隔该毫秒数重复执行 [run]
     *
     * @return 执行间隔毫秒数，默认 -1（单次任务）
     */
    fun getIntervalMs() = -1L

    /**
     * 判断循环任务是否应停止。
     *
     * 仅在 [getIntervalMs] >= 0 时生效。每次 [run] 执行前调用此方法：
     * - 返回 `false` — 继续下一次循环
     * - 返回 `true` — 停止循环，随后执行 [finally] 并结束协程
     *
     * @return `true` 停止循环，`false` 继续执行
     */
    fun cycleStop() = false

    /**
     * 任务的主要执行逻辑。
     *
     * 单次任务：调用一次即结束。
     * 循环任务：按 [getIntervalMs] 间隔重复调用，每次调用前检查 [cycleStop]。
     */
    fun run()

    /**
     * 任务终止时的清理方法。
     *
     * 在以下场景会自动调用：
     * - 单次任务 [run] 执行完毕
     * - 循环任务因 [cycleStop] 返回 true 而终止
     * - 任务被 [cancel][com.liushijiu.manager.TaskManager.cancel] 取消
     * - [TaskManager][com.liushijiu.manager.TaskManager] 关闭
     *
     * 建议在此方法中释放资源、关闭连接等，保证无论正常结束还是被取消都能执行清理。
     */
    fun finally() {

    }

    companion object {
        /**
         * 快速创建 [Task] 实例的工厂方法。
         *
         * 相比 SAM lambda 方式，此方法允许自定义 [key]、[intervalMs] 和 [cycleStop]。
         *
         * @param key        任务标识，默认 ""
         * @param intervalMs 执行间隔（毫秒），默认 -1（单次任务）
         * @param cycleStop  循环终止条件判断，默认始终返回 false
         * @param run        任务主要执行逻辑
         * @return [Task] 实例
         *
         * ## 使用示例
         * ```kotlin
         * // 单次任务
         * Task.simpleTask(run = { saveConfig() })
         *
         * // 循环任务
         * Task.simpleTask("heartbeat", 1000L) { sendHeartbeat() }
         *
         * // 带终止条件的循环任务
         * Task.simpleTask("poll", 500L, cycleStop = { isDone }) { pollStatus() }
         * ```
         */
        fun simpleTask(
            key: String = "",
            intervalMs: Long = -1,
            cycleStop: () -> Boolean = { false },
            run: () -> Unit,
        ): Task = object : Task {
            override fun getKey() = key
            override fun getIntervalMs() = intervalMs
            override fun cycleStop() = cycleStop()
            override fun run() = run()
        }
    }
}

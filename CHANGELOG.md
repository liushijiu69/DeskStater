# 开发历程

## 阶段一：项目搭建
- 基于 Kotlin Multiplatform + Compose Desktop 模板初始化（JVM 目标）
- 配置 Gradle KMP 构建，版本目录统一管理依赖
- 搭建包结构骨架：`manager/`、`task/`、`ui/`、`utils/`、`dao/`、`data/`、`entitys/`

## 阶段二：状态管理
- 设计 `StateManager` 全局单例，基于 `ConcurrentHashMap<String, MutableState<Any>>` 存储
- 支持 `observe(key, default)` 注册观察、`update(key, value)` 更新值触发重组
- 跨线程安全，UI 线程 `by` 委托读取，任意线程 `update` 写入
- 后续将 `update` 从直接传值改为 `(T) -> T` 变换函数形式，lambda 内用 `it` 读取当前值
- 为支持类型推断改为 `inline fun <reified T>`

## 阶段三：任务管理（初版 — 线程模型）
- 设计 `TaskManager` 全局单例，`ConcurrentHashMap` 管理循环任务，`ConcurrentLinkedQueue` 管理单次任务
- `main.kt` 手动创建**服务线程**（轮询消费单次队列）和**计时器线程**（每秒执行所有循环任务）
- 关闭窗口时 `interrupt()` 两个线程

## 阶段四：工具类
- 新增 `FileUtils`（文本文件通用操作，Java NIO，UTF-8，`String`/`File`/`Path` 三重重载）
- 新增 `JsonUtils`（kotlinx-serialization 封装，`toJson`/`fromJson`/`configure`，编译期安全）
- `libs.versions.toml` 添加 `kotlinx-serialization-json` 依赖 + plugin
- 两个工具类均带完整 KDoc 文档注释

## 阶段五：协程化改造
- 删除两条原生线程，所有任务改为协程调度
- `TaskManager` 内部持有 `CoroutineScope(Dispatchers.IO + SupervisorJob())`，与 UI 线程隔离
- 单次任务：`scope.launch { task() }` 即发即走
- 循环任务：`scope.launch { while(isActive) { task(); delay(ms) } }`
- 支持 key 跟踪、`cancel`、`isRunning`

## 阶段六：Task 接口
- 设计 `Task` 为 `fun interface`，支持 SAM 转换
- 方法：`getKey()`、`getIntervalMs()`、`cycleStop()`、`run()`、`finally()`
- `getIntervalMs()` 返回值分流：<0 单次、>=0 循环
- `TaskManager.submit()` 作为唯一入口，自动分流
- 新增工厂函数 `Task.simpleTask()` 方便快速创建
- 删除所有旧版兼容方法

## 阶段七：AGENTS.md
- 编写项目架构文档，记录核心模块 API、线程模型、代码规范
- 用于后续 AI 辅助开发时的上下文参考

## 阶段八：StateManager 类型安全改造
- 新增 `StateKey` 值类型（`@JvmInline value class`），代替裸字符串作为状态 key
- 新增 `AppKeys` 对象，全局状态 key 集中定义，编译期类型安全
- `StateManager` 所有 API 参数从 `String` 改为 `StateKey`
- 新增 `init()` 方法，支持非 Composable 环境初始化状态（不建立重组追踪）
- `update()` 异常提示同步更新为建议使用 `observe()` 或 `init()`

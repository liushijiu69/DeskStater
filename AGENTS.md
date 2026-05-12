# Project Overview

Kotlin Multiplatform + Compose Desktop 桌面项目（JVM 目标），包名 `com.liushijiu`。
核心目标是 UI 层与逻辑层解耦，提供状态管理、任务调度、日志、文件与 JSON 工具的基础设施。

# Tech Stack

- **Kotlin 2.3.21** / Kotlin Multiplatform
- **Compose Multiplatform 1.10.3** + Material3
- **kotlinx-coroutines** 协程（Dispatchers.IO 线程池执行后台任务）
- **kotlinx-serialization-json** (1.8.1) — JSON 序列化/反序列化
- **kotlin-logging (mu)** + SLF4J + Logback — 日志（控制台 + 文件滚动输出）
- **kotlinx-datetime** — 日期时间

# Architecture

```
com.liushijiu
├── main.kt                    # 应用入口，UI 线程（Compose EDT）
├── ui/
│   └── App.kt                 # Compose UI，通过 StateManager 管理状态
├── manager/
│   ├── StateKey.kt            # 类型安全状态键（value class）
│   ├── AppKeys.kt             # 全局状态键集中定义
│   ├── StateManager.kt        # 全局状态注册中心（单例）
│   └── TaskManager.kt         # 全局任务管理器（单例），协程调度
├── task/
│   ├── Task.kt                # 任务接口 (fun interface)
│   └── impl/                  # 具体任务实现
├── utils/
│   ├── FileUtils.kt           # 文本文件通用操作
│   └── JsonUtils.kt           # JSON 序列化/反序列化
├── data/                      # 数据模型
├── dao/                       # 数据访问
└── entitys/                   # 实体类
```

# Core Modules

## StateManager (`manager/StateManager.kt`)

全局单例，`ConcurrentHashMap<String, MutableState<Any>>` 存储，跨线程安全。

所有状态 key 使用类型安全的 [StateKey] 代替裸字符串，集中定义在 [AppKeys] 中。

### API

```kotlin
// 注册并观察状态（Composable 中调用，建立重组追踪）
val count by StateManager.observe(AppKeys.count) { 0 }

// 非 UI 环境初始化状态（不建立重组追踪）
StateManager.init(AppKeys.count) { 0 }

// 更新状态（it 为当前值，更新后触发重组）
StateManager.update(AppKeys.count) { it + 1 }
StateManager.update(AppKeys.text) { "新值" }

// 读取当前值（不触发重组）
val value = StateManager.get<Int>(AppKeys.count) ?: 0

// 判断/清空
StateManager.contain(AppKeys.count)
StateManager.clear()
```

### Rules

| 规则 | 说明 |
|------|------|
| **先注册后 update** | `update` 前 key 必须已通过 `observe` 或 `init` 注册，否则抛 `IllegalStateException` |
| **线程安全** | 任意线程可调用 `update` / `get` / `init` |
| **update 类型推断** | `inline fun <reified T>`，调用时自动从 lambda 推断类型，无法推断时显式指定：`update<Int>(AppKeys.count) { it + 1 }` |
| **clear 后需重新注册** | 清空后旧 `MutableState` 实例游离，须重新 `observe` 或 `init` |

### StateKey & AppKeys

```kotlin
// manager/StateKey.kt —— 类型安全键
@JvmInline
value class StateKey(val key: String)

// manager/AppKeys.kt —— 集中定义全局状态 key
object AppKeys {
    val showContent = StateKey("showContent")
    val count = StateKey("count")
}
```

---

## TaskManager (`manager/TaskManager.kt`)

全局单例，基于协程统一调度任务。内部使用 `CoroutineScope(Dispatchers.IO + SupervisorJob())`，
所有任务在 IO 线程池执行，与 UI 线程完全隔离。

### API

```kotlin
// 提交任务（自动根据 getIntervalMs 分流）
TaskManager.submit(task)

// 管理
TaskManager.cancel(key)      // → Boolean
TaskManager.cancelAll()
TaskManager.isRunning(key)   // → Boolean
TaskManager.shutdown()       // 关闭窗口时调用
```

### Task Types

根据 `Task.getIntervalMs()` 自动分流：

| 返回值 | 类型 | 行为 |
|--------|------|------|
| `< 0` | 单次 | 执行一次 `run()`，自动调用 `finally()`，从容器移除 |
| `>= 0` | 循环 | 每隔 intervalMs 执行 `run()`，每次前检查 `cycleStop()`，终止后调用 `finally()` |

### Lifecycle

- 每个任务一个独立协程
- 同 key 重复 submit → 旧 Job cancel → 旧 `finally()` 执行 → 新任务启动
- 单次任务执行完自动从 `singleJobs` 移除
- 循环任务被取消或 `cycleStop()` 终止后从 `cyclicTasks` 移除
- `shutdown()` → cancel 所有 Job → 每个 Job 的 `finally()` 执行 → `scope.cancel()`

---

## Task (`task/Task.kt`)

`fun interface`，支持 SAM 转换。

### 三种创建方式

```kotlin
// 1. SAM lambda（单次任务，默认 key 为空，无 finally）
TaskManager.submit(Task { println("done") })

// 2. 工厂函数 simpleTask（自定义 key/interval/cycleStop）
TaskManager.submit(Task.simpleTask("heartbeat", 1000L) { sendHeartbeat() })

// 3. 完整 object 实现（需要 finally 清理时）
object MyTask : Task {
    override fun getKey() = "my-task"
    override fun getIntervalMs() = -1L
    override fun run() { /* ... */ }
    override fun finally() { /* 释放资源 */ }
}
```

### Interface Methods

| 方法 | 默认值 | 说明 |
|------|--------|------|
| `getKey()` | `""` | 任务标识，用于跟踪/取消 |
| `getIntervalMs()` | `-1L` | `<0` 单次, `>=0` 循环间隔 |
| `cycleStop()` | `false` | 循环终止条件，仅在 `intervalMs >= 0` 生效 |
| `run()` | — | **唯一抽象方法**，任务主逻辑 |
| `finally()` | 空 | 终止清理，建议放 `try` 的 `finally` 或不放也可 |

---

## Task 编写示例

### 定义任务 (`task/impl/commonTasks.kt`)

```kotlin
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
```

### UI 中调用 (`ui/App.kt`)

```kotlin
import com.liushijiu.task.impl.task1

Button(onClick = { task1() }) {
    Text("点击")
}
```

### 要点

- 用 `TaskManager.submit { }` SAM 方式创建单次任务，无需显式实现 Task 接口
- `run()` 内用 `try-catch` 兜住业务异常，避免协程静默失败
- 耗时操作天然在 IO 线程池执行，UI 线程不会卡顿
- UI 中直接调用 `task1()` 即可触发，返回后协程在后台运行

---

## FileUtils (`utils/FileUtils.kt`)

单例，Java NIO 实现，UTF-8 编码。所有方法提供 `String` / `File` / `Path` 三重重载。

### API

```kotlin
// 读取
FileUtils.readText("file.txt")
FileUtils.readLines("file.txt")

// 写入（覆盖/追加，自动创建父目录）
FileUtils.writeText("out/file.txt", "content")
FileUtils.appendText("log/app.log", "new line")

// 判断
FileUtils.exists("file.txt")
FileUtils.isFile("file.txt")
FileUtils.isDirectory("dir/")

// 操作
FileUtils.delete("file.txt")
FileUtils.copy("src.txt", "dst.txt")
FileUtils.move("src.txt", "dst.txt")
FileUtils.createDirectory("a/b/c")
FileUtils.listFiles("dir/")  // → List<String>
```

---

## JsonUtils (`utils/JsonUtils.kt`)

单例，基于 `kotlinx.serialization`。数据类需标注 `@Serializable`。

### API

```kotlin
@Serializable
data class Config(val host: String, val port: Int)

val json = JsonUtils.toJson(Config("localhost", 8080))
val pretty = JsonUtils.toPrettyJson(config)
val config = JsonUtils.fromJson<Config>(json)

// 自定义配置
JsonUtils.configure {
    ignoreUnknownKeys = true
    isLenient = true
}
```

---

# Threading Model

| 区域 | 线程 | 说明 |
|------|------|------|
| **UI** | AWT EDT (`application {}`) | Compose 渲染，`StateManager.observe` 在此调用 |
| **后台任务** | `Dispatchers.IO` 线程池 | `TaskManager` 内部 scope，所有 `run()` 在此执行 |
| **状态更新** | 任意线程 | `StateManager.update` 可在 UI 或后台线程调用，线程安全 |
| **状态初始化** | 任意线程 | `StateManager.init` 可在任意线程调用，不建立重组追踪 |

# Code Style Conventions

### General

- 全部使用 KDoc 注释（`/** ... */`），方法、类、属性均有文档
- 注释使用中文，清晰简洁
- 工具类统一 `object` 单例，不做依赖注入
- 不添加 `CompositionLocal`，不引入额外 DI 框架

### Naming

| 类型 | 命名 | 示例 |
|------|------|------|
| 包 | `com.liushijiu.*` | `com.liushijiu.manager` |
| 类/接口 | PascalCase | `TaskManager`, `FileUtils` |
| 方法/属性 | camelCase | `getKey()`, `cycleStop()` |
| 文件 | PascalCase + .kt | `StateManager.kt`, `JsonUtils.kt` |

### Imports

- 明确 import，不使用 `*` 通配导入
- 导入顺序：标准库 → Compose → 项目内部 → 第三方

### Error handling

- `try-catch` 在任务 `run()` 内部处理业务异常
- `Task.finally()` 保证清理执行（不论正常结束还是被取消）
- 不抛出未检查异常跨协程边界

### Logging

```kotlin
private val logger = KotlinLogging.logger {}
logger.info("消息")
logger.error(e.message)
```

# Run

```bash
# 开发运行（含 Hot Reload）
./gradlew :composeApp:run

# 编译
./gradlew :composeApp:compileKotlinJvm

# 打包
./gradlew :composeApp:packageMsi
```

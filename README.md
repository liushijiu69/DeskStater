# DeskStater

Kotlin Multiplatform + Compose Desktop 桌面应用。

基于 Kotlin 2.3.21 / Compose Multiplatform 1.10.3 / Material3 构建，提供状态管理、任务调度、日志、文件与 JSON 工具的基础设施。

## 技术栈

| 类别 | 技术 |
|------|------|
| 语言 | Kotlin 2.3.21 |
| UI 框架 | Compose Multiplatform 1.10.3 + Material3 |
| 协程 | kotlinx-coroutines (Dispatchers.IO) |
| 序列化 | kotlinx-serialization-json 1.8.1 |
| 日志 | kotlin-logging + SLF4J + Logback |
| 日期时间 | kotlinx-datetime |
| 构建 | Gradle 8.14.3 |

## 环境要求

- JDK 17+
- IntelliJ IDEA（推荐）或 Android Studio

## 项目结构

```
com.liushijiu
├── main.kt              # 应用入口
├── ui/App.kt            # Compose UI
├── manager/
│   ├── StateKey.kt      # 类型安全状态键
│   ├── AppKeys.kt       # 全局状态键定义
│   ├── StateManager.kt  # 状态管理（单例）
│   └── TaskManager.kt   # 任务调度（单例）
├── task/
│   ├── Task.kt          # 任务接口
│   └── impl/            # 任务实现
├── utils/
│   ├── FileUtils.kt     # 文件操作
│   └── JsonUtils.kt     # JSON 工具
├── dao/                 # 数据访问层
└── data/                # 数据模型
```

## 运行

```shell
# Windows
gradlew.bat :composeApp:run

# macOS / Linux
./gradlew :composeApp:run
```

## 打包

```shell
# Windows 安装包
./gradlew :composeApp:packageMsi

# macOS
./gradlew :composeApp:packageDmg

# Linux
./gradlew :composeApp:packageDeb
```

## License

[MIT](LICENSE)

package com.liushijiu.utils

import java.io.File
import java.nio.charset.Charset
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.nio.file.StandardOpenOption

/**
 * 文本文件通用操作工具类（单例）。
 *
 * 基于 Java NIO / [java.io.File] 实现，提供常见的文本文件读写、复制、移动、删除及目录操作。
 * 所有方法均以 [String] 路径或 [File] / [Path] 对象作为输入，编码统一使用 UTF-8。
 *
 * ## 使用示例
 * ```kotlin
 * // 读取文件
 * val content = FileUtils.readText("config/settings.txt")
 *
 * // 写入文件（自动创建父目录）
 * FileUtils.writeText("output/result.txt", "Hello, World!")
 *
 * // 追加内容
 * FileUtils.appendText("logs/app.log", "2025-01-01 INFO started")
 * ```
 */
object FileUtils {

    /** 默认字符编码 */
    private const val DEFAULT_CHARSET = "UTF-8"

    // ==================== 读取 ====================

    /**
     * 读取文件全部内容为字符串。
     *
     * @param path 文件路径
     * @return 文件全部文本内容
     * @throws NoSuchFileException 文件不存在
     * @throws IOException 读取失败
     */
    fun readText(path: String): String = readText(Path.of(path))

    /**
     * 读取文件全部内容为字符串。
     *
     * @param file 文件对象
     * @return 文件全部文本内容
     */
    fun readText(file: File): String = readText(file.toPath())

    /**
     * 读取文件全部内容为字符串。
     *
     * @param path NIO 路径对象
     * @return 文件全部文本内容
     */
    fun readText(path: Path): String = Files.readString(path, Charset.forName(DEFAULT_CHARSET))

    /**
     * 按行读取文件，返回行列表。
     *
     * @param path 文件路径
     * @return 文件中所有行的列表（不含行尾分隔符）
     */
    fun readLines(path: String): List<String> = readLines(Path.of(path))

    /**
     * 按行读取文件，返回行列表。
     *
     * @param file 文件对象
     * @return 文件中所有行的列表
     */
    fun readLines(file: File): List<String> = readLines(file.toPath())

    /**
     * 按行读取文件，返回行列表。
     *
     * @param path NIO 路径对象
     * @return 文件中所有行的列表
     */
    fun readLines(path: Path): List<String> = Files.readAllLines(path, Charset.forName(DEFAULT_CHARSET))

    // ==================== 写入 ====================

    /**
     * 将字符串写入文件（覆盖模式）。
     *
     * 如果文件所在目录不存在，会自动创建。
     *
     * @param path 文件路径
     * @param text 要写入的文本内容
     */
    fun writeText(path: String, text: String) = writeText(Path.of(path), text)

    /**
     * 将字符串写入文件（覆盖模式）。
     *
     * 如果文件所在目录不存在，会自动创建。
     *
     * @param file 文件对象
     * @param text 要写入的文本内容
     */
    fun writeText(file: File, text: String) = writeText(file.toPath(), text)

    /**
     * 将字符串写入文件（覆盖模式）。
     *
     * 如果文件所在目录不存在，会自动创建。
     *
     * @param path NIO 路径对象
     * @param text 要写入的文本内容
     */
    fun writeText(path: Path, text: String) {
        ensureParentDir(path)
        Files.writeString(path, text, Charset.forName(DEFAULT_CHARSET))
    }

    /**
     * 将字符串追加到文件末尾。
     *
     * 如果文件不存在会自动创建；父目录不存在也会自动创建。
     *
     * @param path 文件路径
     * @param text 要追加的文本内容
     */
    fun appendText(path: String, text: String) = appendText(Path.of(path), text)

    /**
     * 将字符串追加到文件末尾。
     *
     * 如果文件不存在会自动创建；父目录不存在也会自动创建。
     *
     * @param file 文件对象
     * @param text 要追加的文本内容
     */
    fun appendText(file: File, text: String) = appendText(file.toPath(), text)

    /**
     * 将字符串追加到文件末尾。
     *
     * 如果文件不存在会自动创建；父目录不存在也会自动创建。
     *
     * @param path NIO 路径对象
     * @param text 要追加的文本内容
     */
    fun appendText(path: Path, text: String) {
        ensureParentDir(path)
        Files.writeString(
            path,
            text,
            Charset.forName(DEFAULT_CHARSET),
            StandardOpenOption.CREATE,
            StandardOpenOption.APPEND,
        )
    }

    // ==================== 判断与删除 ====================

    /**
     * 判断文件或目录是否存在。
     *
     * @param path 文件路径
     * @return `true` 如果存在，`false` 如果不存在
     */
    fun exists(path: String): Boolean = exists(Path.of(path))

    /**
     * 判断文件或目录是否存在。
     *
     * @param file 文件对象
     * @return `true` 如果存在
     */
    fun exists(file: File): Boolean = file.exists()

    /**
     * 判断文件或目录是否存在。
     *
     * @param path NIO 路径对象
     * @return `true` 如果存在
     */
    fun exists(path: Path): Boolean = Files.exists(path)

    /**
     * 判断指定路径是否为文件（而非目录）。
     *
     * @param path 文件路径
     * @return `true` 如果是常规文件
     */
    fun isFile(path: String): Boolean = isFile(Path.of(path))

    /**
     * 判断指定路径是否为文件（而非目录）。
     *
     * @param path NIO 路径对象
     * @return `true` 如果是常规文件
     */
    fun isFile(path: Path): Boolean = Files.isRegularFile(path)

    /**
     * 判断指定路径是否为目录。
     *
     * @param path 目录路径
     * @return `true` 如果是目录
     */
    fun isDirectory(path: String): Boolean = isDirectory(Path.of(path))

    /**
     * 判断指定路径是否为目录。
     *
     * @param path NIO 路径对象
     * @return `true` 如果是目录
     */
    fun isDirectory(path: Path): Boolean = Files.isDirectory(path)

    /**
     * 删除文件或空目录。
     *
     * 如果路径不存在，返回 `false`。
     *
     * @param path 要删除的文件/目录路径
     * @return `true` 如果删除成功，`false` 如果路径不存在
     */
    fun delete(path: String): Boolean = delete(Path.of(path))

    /**
     * 删除文件或空目录。
     *
     * @param file 要删除的文件对象
     * @return `true` 如果删除成功
     */
    fun delete(file: File): Boolean = file.delete()

    /**
     * 删除文件或空目录。
     *
     * @param path NIO 路径对象
     * @return `true` 如果删除成功
     */
    fun delete(path: Path): Boolean = Files.deleteIfExists(path)

    // ==================== 复制与移动 ====================

    /**
     * 复制文件。
     *
     * 目标文件已存在时会被覆盖；父目录不存在会自动创建。
     *
     * @param source 源文件路径
     * @param target 目标文件路径
     */
    fun copy(source: String, target: String) = copy(Path.of(source), Path.of(target))

    /**
     * 复制文件。
     *
     * 目标文件已存在时会被覆盖；父目录不存在会自动创建。
     *
     * @param source NIO 源路径
     * @param target NIO 目标路径
     */
    fun copy(source: Path, target: Path) {
        ensureParentDir(target)
        Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING)
    }

    /**
     * 移动文件或重命名。
     *
     * 目标文件已存在时会被覆盖；父目录不存在会自动创建。
     *
     * @param source 源文件路径
     * @param target 目标文件路径
     */
    fun move(source: String, target: String) = move(Path.of(source), Path.of(target))

    /**
     * 移动文件或重命名。
     *
     * 目标文件已存在时会被覆盖；父目录不存在会自动创建。
     *
     * @param source NIO 源路径
     * @param target NIO 目标路径
     */
    fun move(source: Path, target: Path) {
        ensureParentDir(target)
        Files.move(source, target, StandardCopyOption.REPLACE_EXISTING)
    }

    // ==================== 目录操作 ====================

    /**
     * 创建目录（含所有必需的父目录）。
     *
     * 如果目录已存在则什么也不做。
     *
     * @param path 目录路径
     */
    fun createDirectory(path: String) = createDirectory(Path.of(path))

    /**
     * 创建目录（含所有必需的父目录）。
     *
     * @param path NIO 路径对象
     */
    fun createDirectory(path: Path) {
        Files.createDirectories(path)
    }

    /**
     * 列出指定目录下的所有文件和子目录名。
     *
     * @param dirPath 目录路径
     * @return 文件名/目录名列表；如果目录不存在或为空，返回空列表
     */
    fun listFiles(dirPath: String): List<String> = listFiles(Path.of(dirPath))

    /**
     * 列出指定目录下的所有文件和子目录名。
     *
     * @param dirPath NIO 目录路径
     * @return 文件名/目录名列表
     */
    fun listFiles(dirPath: Path): List<String> {
        if (!Files.isDirectory(dirPath)) return emptyList()
        return Files.list(dirPath).use { stream -> stream.map { it.fileName.toString() }.toList() }
    }

    // ==================== 内部工具 ====================

    /**
     * 确保文件的父目录存在，不存在则自动创建。
     */
    private fun ensureParentDir(path: Path) {
        path.parent?.let { Files.createDirectories(it) }
    }
}

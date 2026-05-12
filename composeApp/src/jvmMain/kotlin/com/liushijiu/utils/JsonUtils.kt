package com.liushijiu.utils

import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.SerializationStrategy
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonBuilder
import kotlinx.serialization.modules.SerializersModule

/**
 * JSON 序列化/反序列化工具类（单例）。
 *
 * 基于 [kotlinx.serialization] 实现，提供 Kotlin 数据类与 JSON 字符串之间的双向转换。
 * 注意：目标类型必须标注 [@Serializable][kotlinx.serialization.Serializable] 注解。
 *
 * ## 使用示例
 * ```kotlin
 * @Serializable
 * data class Config(val host: String, val port: Int)
 *
 * // 对象 → JSON 字符串
 * val json = JsonUtils.toJson(Config("localhost", 8080))
 *
 * // JSON 字符串 → 对象
 * val config = JsonUtils.fromJson<Config>(json)
 * ```
 *
 * ## 自定义配置
 * 如需自定义 [Json] 实例（如忽略未知字段、宽松解析等），可通过 [configure] 方法重建：
 * ```kotlin
 * JsonUtils.configure {
 *     ignoreUnknownKeys = true
 *     isLenient = true
 * }
 * ```
 */
object JsonUtils {

    /**
     * 内部 [Json] 实例，默认配置：
     * - 紧凑输出（不美化）
     * - 编码默认值（避免 null 字段被剔除）
     */
    @PublishedApi
    internal var json: Json = Json {
        prettyPrint = false
        encodeDefaults = true
        ignoreUnknownKeys = false
        isLenient = false
    }

    /**
     * 重新配置底层的 [Json] 实例。
     *
     * 该方法会创建一个新的 [Json] 实例替换现有实例，后续所有操作均使用新配置。
     *
     * @param block 配置 lambda，接收 [JsonBuilder]
     *
     * ## 示例
     * ```kotlin
     * JsonUtils.configure {
     *     ignoreUnknownKeys = true
     *     prettyPrint = true
     * }
     * ```
     */
    fun configure(block: JsonBuilder.() -> Unit) {
        json = Json(builderAction = block)
    }

    /**
     * 为多态序列化注册自定义 [SerializersModule]。
     *
     * 常用于 sealed class / 接口多态的场景。
     *
     * @param module 序列化器模块
     *
     * ## 示例
     * ```kotlin
     * JsonUtils.withSerializersModule(SerializersModule {
     *     polymorphic(Event::class) { subclass(ClickEvent::class) }
     * })
     * ```
     */
    fun withSerializersModule(module: SerializersModule) {
        json = kotlinx.serialization.json.Json(json) { serializersModule = module }
    }

    // ==================== 序列化（对象 → JSON） ====================

    /**
     * 将对象序列化为紧凑的 JSON 字符串（无多余空格/换行）。
     *
     * @param T 对象类型，必须标注 [@Serializable]
     * @param obj 要序列化的对象
     * @return 紧凑格式的 JSON 字符串
     */
    inline fun <reified T> toJson(obj: T): String = json.encodeToString(obj)

    /**
     * 使用指定的序列化策略将对象序列化为 JSON 字符串。
     *
     * @param T 对象类型
     * @param serializer 自定义序列化器
     * @param obj 要序列化的对象
     * @return JSON 字符串
     */
    fun <T> toJson(serializer: SerializationStrategy<T>, obj: T): String =
        json.encodeToString(serializer, obj)

    /**
     * 将对象序列化为美化的 JSON 字符串（带缩进和换行）。
     *
     * 此方法内部临时创建美化的 [Json] 实例，不会影响全局配置。
     *
     * @param T 对象类型，必须标注 [@Serializable]
     * @param obj 要序列化的对象
     * @return 美化格式的 JSON 字符串
     */
    inline fun <reified T> toPrettyJson(obj: T): String {
        val prettyJson = kotlinx.serialization.json.Json(json) { prettyPrint = true }
        return prettyJson.encodeToString(obj)
    }

    /**
     * 使用指定的序列化策略将对象序列化为美化的 JSON 字符串。
     *
     * @param T 对象类型
     * @param serializer 自定义序列化器
     * @param obj 要序列化的对象
     * @return 美化格式的 JSON 字符串
     */
    fun <T> toPrettyJson(serializer: SerializationStrategy<T>, obj: T): String {
        val prettyJson = kotlinx.serialization.json.Json(json) { prettyPrint = true }
        return prettyJson.encodeToString(serializer, obj)
    }

    // ==================== 反序列化（JSON → 对象） ====================

    /**
     * 将 JSON 字符串反序列化为指定类型的对象。
     *
     * @param T 对象类型，必须标注 [@Serializable]
     * @param jsonString JSON 字符串
     * @return 反序列化后的对象
     */
    inline fun <reified T> fromJson(jsonString: String): T =
        json.decodeFromString(jsonString)

    /**
     * 使用指定的反序列化策略将 JSON 字符串反序列化为对象。
     *
     * @param T 对象类型
     * @param deserializer 自定义反序列化器
     * @param jsonString JSON 字符串
     * @return 反序列化后的对象
     */
    fun <T> fromJson(deserializer: DeserializationStrategy<T>, jsonString: String): T =
        json.decodeFromString(deserializer, jsonString)
}

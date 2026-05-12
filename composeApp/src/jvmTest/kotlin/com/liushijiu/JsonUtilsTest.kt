package com.liushijiu

import com.liushijiu.utils.JsonUtils
import kotlinx.serialization.Serializable
import kotlin.test.Test
import kotlin.test.BeforeTest
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@Serializable
data class TestConfig(val host: String, val port: Int, val debug: Boolean = false)

@Serializable
data class NestedData(val name: String, val config: TestConfig)

class JsonUtilsTest {

    @BeforeTest
    fun setup() {
        JsonUtils.configure {
            prettyPrint = false
            encodeDefaults = true
            ignoreUnknownKeys = false
            isLenient = false
        }
    }

    @Test
    fun `toJson and fromJson roundtrip`() {
        val obj = TestConfig("localhost", 8080, true)
        val json = JsonUtils.toJson(obj)
        val restored = JsonUtils.fromJson<TestConfig>(json)
        assertEquals(obj, restored)
    }

    @Test
    fun `toJson produces compact output`() {
        val obj = TestConfig("localhost", 8080)
        val json = JsonUtils.toJson(obj)
        assertNotNull(json)
        assertTrue(!json.contains("\n"))
    }

    @Test
    fun `toPrettyJson produces formatted output`() {
        val obj = TestConfig("localhost", 8080)
        val pretty = JsonUtils.toPrettyJson(obj)
        assertTrue(pretty.contains("\n"))
        assertTrue(pretty.contains("  "))
    }

    @Test
    fun `fromJson parses valid string`() {
        val json = """{"host":"example.com","port":443}"""
        val obj = JsonUtils.fromJson<TestConfig>(json)
        assertEquals("example.com", obj.host)
        assertEquals(443, obj.port)
    }

    @Test
    fun `encodeDefaults includes default values`() {
        val obj = TestConfig("localhost", 8080)
        val json = JsonUtils.toJson(obj)
        assertTrue(json.contains("false"))
    }

    @Test
    fun `nested objects serialize and deserialize`() {
        val obj = NestedData("test", TestConfig("localhost", 8080))
        val json = JsonUtils.toJson(obj)
        val restored = JsonUtils.fromJson<NestedData>(json)
        assertEquals(obj, restored)
    }

    @Test
    fun `configure updates json instance`() {
        JsonUtils.configure {
            prettyPrint = true
            encodeDefaults = true
        }
        val obj = TestConfig("localhost", 8080)
        val json = JsonUtils.toJson(obj)
        assertTrue(json.contains("\n"))
    }
}

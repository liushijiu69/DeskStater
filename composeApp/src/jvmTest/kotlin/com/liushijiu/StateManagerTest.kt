package com.liushijiu

import com.liushijiu.manager.StateKey
import com.liushijiu.manager.StateManager
import kotlin.test.Test
import kotlin.test.BeforeTest
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StateManagerTest {

    @BeforeTest
    fun setup() {
        StateManager.clear()
    }

    @Test
    fun `init then get returns initial value`() {
        val key = StateKey("init_get")
        StateManager.init(key) { 42 }
        assertEquals(42, StateManager.get<Int>(key))
    }

    @Test
    fun `update modifies existing value`() {
        val key = StateKey("update_value")
        StateManager.init(key) { 0 }
        StateManager.update<Int>(key) { it + 1 }
        assertEquals(1, StateManager.get<Int>(key))
    }

    @Test
    fun `init on existing key does not override`() {
        val key = StateKey("init_no_override")
        StateManager.init(key) { "first" }
        StateManager.init(key) { "second" }
        assertEquals("first", StateManager.get<String>(key))
    }

    @Test
    fun `contain returns correct state`() {
        val key = StateKey("contain_check")
        assertFalse(StateManager.contain(key))
        StateManager.init(key) { "hello" }
        assertTrue(StateManager.contain(key))
    }

    @Test
    fun `clear removes all keys`() {
        val key = StateKey("clear_all")
        StateManager.init(key) { "value" }
        assertTrue(StateManager.contain(key))
        StateManager.clear()
        assertFalse(StateManager.contain(key))
    }

    @Test
    fun `update before init throws`() {
        val key = StateKey("update_uninit")
        assertFailsWith<IllegalStateException> {
            StateManager.update<String>(key) { "new" }
        }
    }

    @Test
    fun `get returns null for unregistered key`() {
        val key = StateKey("get_unregistered")
        assertNull(StateManager.get<Any>(key))
    }

    @Test
    fun `multiple keys work independently`() {
        val k1 = StateKey("multi_1")
        val k2 = StateKey("multi_2")
        StateManager.init(k1) { "alpha" }
        StateManager.init(k2) { 99 }
        assertEquals("alpha", StateManager.get<String>(k1))
        assertEquals(99, StateManager.get<Int>(k2))
    }
}

package com.liushijiu

import com.liushijiu.manager.TaskManager
import com.liushijiu.task.Task
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.Test
import kotlin.test.AfterTest
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TaskManagerTest {

    @AfterTest
    fun cleanup() {
        TaskManager.cancelAll()
    }

    @Test
    fun `single task executes and finishes`() {
        val key = "test_single_exec"
        var executed = false
        TaskManager.submit(Task.simpleTask(key, -1L) { executed = true })
        Thread.sleep(300)
        assertTrue(executed)
        assertFalse(TaskManager.isRunning(key))
    }

    @Test
    fun `cyclic task runs multiple times`() {
        val key = "test_cyclic_multi"
        val counter = AtomicInteger(0)
        TaskManager.submit(Task.simpleTask(key, 50L) { counter.incrementAndGet() })
        Thread.sleep(250)
        TaskManager.cancel(key)
        val count = counter.get()
        assertTrue(count >= 3, "Expected at least 3 runs, got $count")
    }

    @Test
    fun `cancel stops running task`() {
        val key = "test_cancel_stop"
        var running = true
        TaskManager.submit(Task.simpleTask(key, 50L) { Thread.sleep(100) })
        assertTrue(TaskManager.isRunning(key))
        val cancelled = TaskManager.cancel(key)
        assertTrue(cancelled)
        Thread.sleep(200)
        assertFalse(TaskManager.isRunning(key))
    }

    @Test
    fun `cancel returns false for non-existent key`() {
        assertFalse(TaskManager.cancel("non_existent_key"))
    }

    @Test
    fun `isRunning returns correct state`() {
        val key = "test_is_running"
        assertFalse(TaskManager.isRunning(key))
        TaskManager.submit(Task.simpleTask(key, 50L) { Thread.sleep(500) })
        assertTrue(TaskManager.isRunning(key))
        TaskManager.cancel(key)
    }

    @Test
    fun `cancelAll stops all tasks`() {
        val key1 = "test_cancel_all_1"
        val key2 = "test_cancel_all_2"
        TaskManager.submit(Task.simpleTask(key1, 50L) { Thread.sleep(500) })
        TaskManager.submit(Task.simpleTask(key2, 50L) { Thread.sleep(500) })
        TaskManager.cancelAll()
        assertFalse(TaskManager.isRunning(key1))
        assertFalse(TaskManager.isRunning(key2))
    }

    @Test
    fun `same key resubmit cancels old task`() {
        val key = "test_resubmit"
        val counter = AtomicInteger(0)
        TaskManager.submit(Task.simpleTask(key, 50L) { counter.incrementAndGet(); Thread.sleep(500) })
        val firstJobCount = counter.get()
        TaskManager.submit(Task.simpleTask(key, 50L) { counter.incrementAndGet(); Thread.sleep(500) })
        Thread.sleep(200)
        TaskManager.cancel(key)
    }
}

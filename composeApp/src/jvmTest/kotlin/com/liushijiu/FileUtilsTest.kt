package com.liushijiu

import com.liushijiu.utils.FileUtils
import java.nio.file.Files
import java.nio.file.Path
import java.util.Comparator
import kotlin.test.Test
import kotlin.test.AfterTest
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FileUtilsTest {

    private val tempDir: Path = Files.createTempDirectory("deskstater-test-")
    private fun path(name: String) = tempDir.resolve(name).toString()

    @AfterTest
    fun cleanup() {
        if (Files.exists(tempDir)) {
            Files.walk(tempDir).sorted(Comparator.reverseOrder()).forEach { Files.deleteIfExists(it) }
        }
    }

    @Test
    fun `writeText then readText roundtrip`() {
        val file = path("roundtrip.txt")
        FileUtils.writeText(file, "Hello, World!")
        assertEquals("Hello, World!", FileUtils.readText(file))
    }

    @Test
    fun `appendText adds content`() {
        val file = path("append.txt")
        FileUtils.writeText(file, "line1\n")
        FileUtils.appendText(file, "line2\n")
        val lines = FileUtils.readLines(file)
        assertEquals(listOf("line1", "line2"), lines)
    }

    @Test
    fun `exists returns false for non-existent file`() {
        assertFalse(FileUtils.exists(path("nonexistent.txt")))
    }

    @Test
    fun `exists returns true after write`() {
        val file = path("exist_check.txt")
        assertFalse(FileUtils.exists(file))
        FileUtils.writeText(file, "content")
        assertTrue(FileUtils.exists(file))
    }

    @Test
    fun `isFile and isDirectory`() {
        val file = path("type_check.txt")
        FileUtils.writeText(file, "content")
        assertTrue(FileUtils.isFile(file))
        val dir = path("subdir")
        FileUtils.createDirectory(dir)
        assertTrue(FileUtils.isDirectory(dir))
    }

    @Test
    fun `delete removes file`() {
        val file = path("delete_me.txt")
        FileUtils.writeText(file, "to delete")
        assertTrue(FileUtils.delete(file))
        assertFalse(FileUtils.exists(file))
    }

    @Test
    fun `delete returns false for non-existent`() {
        assertFalse(FileUtils.delete(path("ghost.txt")))
    }

    @Test
    fun `copy duplicates file content`() {
        val src = path("source.txt")
        val dst = path("dest.txt")
        FileUtils.writeText(src, "copy content")
        FileUtils.copy(src, dst)
        assertEquals("copy content", FileUtils.readText(dst))
    }

    @Test
    fun `move relocates file`() {
        val src = path("move_src.txt")
        val dst = path("move_dst.txt")
        FileUtils.writeText(src, "move content")
        FileUtils.move(src, dst)
        assertFalse(FileUtils.exists(src))
        assertTrue(FileUtils.exists(dst))
        assertEquals("move content", FileUtils.readText(dst))
    }

    @Test
    fun `createDirectory creates parent directories`() {
        val dir = path("a/b/c")
        FileUtils.createDirectory(dir)
        assertTrue(FileUtils.isDirectory(dir))
    }

    @Test
    fun `listFiles returns correct entries`() {
        FileUtils.writeText(path("f1.txt"), "1")
        FileUtils.writeText(path("f2.txt"), "2")
        FileUtils.createDirectory(path("sub"))
        val files = FileUtils.listFiles(tempDir.toString())
        assertTrue("f1.txt" in files)
        assertTrue("f2.txt" in files)
        assertTrue("sub" in files)
    }

    @Test
    fun `listFiles returns empty for non-existent dir`() {
        assertEquals(emptyList(), FileUtils.listFiles(path("ghost_dir")))
    }
}

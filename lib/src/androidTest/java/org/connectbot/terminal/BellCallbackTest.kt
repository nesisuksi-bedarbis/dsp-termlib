package org.connectbot.terminal

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class BellCallbackTest {

    @Test
    fun bellByteTriggersOnBellCallback() {
        val latch = CountDownLatch(1)
        var bellCount = 0

        val emulator = TerminalEmulatorFactory.create(
            initialRows = 24,
            initialCols = 80,
            onBell = {
                bellCount++
                latch.countDown()
            },
        )

        emulator.writeInput(byteArrayOf(0x07))

        InstrumentationRegistry.getInstrumentation().waitForIdleSync()
        latch.await(2, TimeUnit.SECONDS)

        assertEquals("onBell should fire exactly once", 1, bellCount)
    }

    @Test
    fun multipleBellBytesTriggerMultipleCallbacks() {
        val latch = CountDownLatch(3)
        var bellCount = 0

        val emulator = TerminalEmulatorFactory.create(
            initialRows = 24,
            initialCols = 80,
            onBell = {
                bellCount++
                latch.countDown()
            },
        )

        emulator.writeInput(byteArrayOf(0x07, 0x07, 0x07))

        InstrumentationRegistry.getInstrumentation().waitForIdleSync()
        latch.await(2, TimeUnit.SECONDS)

        assertEquals("onBell should fire 3 times", 3, bellCount)
    }

    @Test
    fun bellEmbeddedInTextTriggersCallback() {
        val latch = CountDownLatch(1)
        var bellCount = 0

        val emulator = TerminalEmulatorFactory.create(
            initialRows = 24,
            initialCols = 80,
            onBell = {
                bellCount++
                latch.countDown()
            },
        )

        emulator.writeInput("hello\u0007world".toByteArray())

        InstrumentationRegistry.getInstrumentation().waitForIdleSync()
        latch.await(2, TimeUnit.SECONDS)

        assertEquals(1, bellCount)

        // Verify text rendered correctly (bell is non-printing)
        val impl = emulator as TerminalEmulatorImpl
        impl.processPendingUpdates()
        val snapshot = impl.snapshot.value
        val text = snapshot.lines[0].cells.map { it.char }.joinToString("")
            .trimEnd('\u0000', ' ')
        assertEquals("helloworld", text)
    }

    @Test
    fun noBellCallbackWhenNullDoesNotCrash() {
        val emulator = TerminalEmulatorFactory.create(
            initialRows = 24,
            initialCols = 80,
        )

        emulator.writeInput(byteArrayOf(0x07))
        InstrumentationRegistry.getInstrumentation().waitForIdleSync()
        // No assertion needed — test passes if no exception
    }
}

package com.enzatech.habitos.data.db

import org.junit.Assert.assertEquals
import org.junit.Test

class ConvertersTest {
    private val converters = Converters()

    @Test fun taskStatusRoundTrips() {
        TaskStatus.entries.forEach { status ->
            assertEquals(status.name, converters.taskStatusToString(status))
            assertEquals(status, converters.stringToTaskStatus(status.name))
        }
    }

    @Test fun focusStatusRoundTrips() {
        FocusStatus.entries.forEach { status ->
            assertEquals(status.name, converters.focusStatusToString(status))
            assertEquals(status, converters.stringToFocusStatus(status.name))
        }
    }

    @Test fun convertersPreserveNull() {
        assertEquals(null, converters.taskStatusToString(null))
        assertEquals(null, converters.stringToTaskStatus(null))
        assertEquals(null, converters.focusStatusToString(null))
        assertEquals(null, converters.stringToFocusStatus(null))
    }
}

package com.spark.app.core.designsystem.components

import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SparkSheetHostStateTest {

    private fun testEntry(id: Long, title: String): SparkSheetEntry = SparkSheetEntry(
        id = id,
        title = title,
        onDismiss = {},
        onCloseClick = {},
        showCloseButton = false,
        modifier = Modifier,
        maxHeightFraction = 0.85f,
        bodySpacing = 16.dp,
        horizontalAlignment = Alignment.Start,
        footer = null,
        content = {},
    )

    @Test
    fun `stacked sheets restore underlying sheet when top sheet dismisses`() {
        val host = SparkSheetHostState()
        val managerSheet = testEntry(id = 1L, title = "Routines")
        val confirmSheet = testEntry(id = 2L, title = "Delete Routine?")

        host.show(managerSheet)
        assertEquals(1L, host.activeEntry?.id)
        assertEquals(1, host.entryCount)

        host.show(confirmSheet)
        assertEquals(2L, host.activeEntry?.id)
        assertEquals(2, host.entryCount)

        // Dismissing top sheet must restore the underlying sheet rather than clearing activeEntry
        host.dismiss(confirmSheet.id)
        assertEquals(1L, host.activeEntry?.id)
        assertEquals(1, host.entryCount)

        host.dismiss(managerSheet.id)
        assertNull(host.activeEntry)
        assertEquals(0, host.entryCount)
    }

    @Test
    fun `out-of-order dismissal removes only target entry and never orphans active state`() {
        val host = SparkSheetHostState()
        val sheetA = testEntry(id = 10L, title = "Sheet A")
        val sheetB = testEntry(id = 20L, title = "Sheet B")

        host.show(sheetA)
        host.show(sheetB)

        // Underlying sheet disposes first -> top sheet remains active
        host.dismiss(sheetA.id)
        assertEquals(20L, host.activeEntry?.id)
        assertEquals(1, host.entryCount)

        // Dismissing unknown id is a safe no-op
        host.dismiss(999L)
        assertEquals(20L, host.activeEntry?.id)

        host.dismiss(sheetB.id)
        assertNull(host.activeEntry)
        assertEquals(0, host.entryCount)
    }

    @Test
    fun `rapid re-show is idempotent and supports repeated open-close cycles`() {
        val host = SparkSheetHostState()
        val sheet = testEntry(id = 42L, title = "Quick Add")

        host.show(sheet)
        host.show(sheet)
        assertEquals(1, host.entryCount)
        assertEquals(42L, host.activeEntry?.id)

        host.dismiss(sheet.id)
        assertNull(host.activeEntry)

        val nextSheet = testEntry(id = 43L, title = "Routines")
        host.show(nextSheet)
        assertEquals(43L, host.activeEntry?.id)
        assertEquals(1, host.entryCount)

        host.clear()
        assertNull(host.activeEntry)
        assertEquals(0, host.entryCount)
    }
}

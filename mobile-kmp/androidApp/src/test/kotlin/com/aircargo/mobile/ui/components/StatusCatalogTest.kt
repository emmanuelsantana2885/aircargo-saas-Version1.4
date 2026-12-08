package com.aircargo.mobile.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * El DoD de F02 pide que `StatusChip` cubra *todos* los estados de ULD, MAWB,
 * recibo y sincronización. Este test hace que el catálogo no pueda quedarse
 * corto sin romper el build.
 */
class StatusCatalogTest {

    @Test
    fun `cada estado tiene etiqueta y representacion visual`() {
        BusinessStatus.entries.forEach { status ->
            assertTrue("$status sin etiqueta", status.labelRes != 0)
            val visual = StatusCatalog.visualOf(status)
            assertNotNull("$status sin tono", visual.tone)
            assertEquals("$status con tono transparente", true, visual.tone.accent.alpha > 0f)
        }
    }

    @Test
    fun `las cuatro familias tienen estados`() {
        StatusFamily.entries.forEach { family ->
            assertTrue("familia $family vacía", StatusCatalog.byFamily(family).isNotEmpty())
        }
    }

    @Test
    fun `el catalogo cubre todos los estados del backend`() {
        // Lista tomada de los enums del backend (uld-service, mawb-service,
        // warehouse-service y la cola offline del shared module).
        val backendStatuses = listOf(
            "OPEN", "BUILT", "SEALED", "LOADED", "OFFLOADED", "LEFT_BEHIND",
            "BOOKED", "RECEIVED", "MANIFESTED", "DEPARTED", "ARRIVED",
            "DRAFT", "EMITTED",
            "PENDING", "IN_PROGRESS", "SYNCED", "REJECTED", "NEEDS_RECONCILIATION",
        )
        backendStatuses.forEach { raw ->
            assertNotNull("el catálogo no reconoce el estado $raw", StatusCatalog.parse(raw))
        }
    }

    @Test
    fun `parse tolera espacios y guiones y descarta lo desconocido`() {
        assertEquals(BusinessStatus.ULD_LEFT_BEHIND, StatusCatalog.parse("left behind"))
        assertEquals(BusinessStatus.ULD_LEFT_BEHIND, StatusCatalog.parse("left-behind"))
        assertEquals(BusinessStatus.SYNC_NEEDS_RECONCILIATION, StatusCatalog.parse("needs reconciliation"))
        assertNull(StatusCatalog.parse("¿ESTADO_RARO?"))
        assertNull(StatusCatalog.parse(null))
    }

    @Test
    fun `la cola offline mapea a su estado mas grave`() {
        assertEquals(BusinessStatus.SYNC_NEEDS_RECONCILIATION, syncStatusFor(1, 1, 1, 1))
        assertEquals(BusinessStatus.SYNC_REJECTED, syncStatusFor(1, 1, 1, 0))
        assertEquals(BusinessStatus.SYNC_IN_PROGRESS, syncStatusFor(1, 1, 0, 0))
        assertEquals(BusinessStatus.SYNC_PENDING, syncStatusFor(1, 0, 0, 0))
        assertEquals(BusinessStatus.SYNC_SYNCED, syncStatusFor(0, 0, 0, 0))
    }
}

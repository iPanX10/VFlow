package com.aevon.vflow

import com.aevon.vflow.data.defaultCategories
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

class CategoryDefaultsTest {
    @Test
    fun defaultCategoriesUseImportanceScale() {
        val weights = defaultCategories(Instant.EPOCH).associate { it.name to it.priorityWeight }

        assertEquals(
            mapOf(
                "Academic" to 4,
                "Professional" to 4,
                "Organization" to 3,
                "Personal" to 1,
            ),
            weights,
        )
    }
}

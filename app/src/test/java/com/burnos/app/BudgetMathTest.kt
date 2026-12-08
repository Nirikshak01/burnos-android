package com.burnos.app

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BudgetMathTest {
    @Test
    fun travelShowcaseBudgetBarsSumUnderCap() {
        val candidates = listOf(
            File("src/main/assets/showcase/travel.openui"),
            File("app/src/main/assets/showcase/travel.openui"),
        )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("Could not locate travel.openui showcase file")

        val regex = Regex("""BudgetBar\("([^"]+)",\s*([0-9]+(?:\.[0-9]+)?),\s*([0-9]+(?:\.[0-9]+)?)""")
        val matches = regex.findAll(file.readText()).toList()
        assertEquals(4, matches.size)

        val totalSpent = matches.sumOf { it.groupValues[2].toDouble() }
        val budgetCap = matches.first().groupValues[3].toDouble()
        assertEquals(9400.0, totalSpent, 0.01)
        assertTrue(totalSpent <= budgetCap)
    }
}

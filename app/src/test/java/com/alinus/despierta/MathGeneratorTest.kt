// SPDX-License-Identifier: AGPL-3.0-only
package com.alinus.despierta

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MathGeneratorTest {

    @Test
    fun `todos los niveles dan respuestas no negativas`() {
        Difficulty.ALL.forEach { difficulty ->
            repeat(1_000) {
                val problem = MathGenerator.generate(difficulty)
                assertTrue(
                    "${difficulty.label}: ${problem.text} = ${problem.answer}",
                    problem.answer >= 0
                )
                assertFalse(problem.text.contains("− −"))
            }
        }
    }

    @Test
    fun `los niveles nuevos son mas largos que los basicos`() {
        val facil = MathGenerator.generateList(Difficulty.FACIL, 200).average { it.text.length }
        val maestro = MathGenerator.generateList(Difficulty.MAESTRO, 200).average { it.text.length }
        assertTrue("Maestro ($maestro) debería ser más largo que Fácil ($facil)", maestro > facil + 3)
    }

    private fun List<MathProblem>.average(selector: (MathProblem) -> Int): Double =
        map(selector).average()
}

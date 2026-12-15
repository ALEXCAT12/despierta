// SPDX-License-Identifier: AGPL-3.0-only
package com.alinus.despierta

import java.util.Calendar
import kotlin.random.Random

enum class Difficulty(val label: String, val description: String) {
    FACIL("Fácil", "Sumas y restas pequeñas"),
    MEDIA("Media", "Tablas, divisiones y mezclas"),
    DIFICIL("Difícil", "Operaciones combinadas"),
    EXPERTO("Experto", "Multiplicaciones largas, cuadrados y divisiones grandes"),
    MAESTRO("Maestro", "Expresiones de varios pasos y productos triples");

    companion object {
        val ALL = entries
    }
}

data class MathProblem(val text: String, val answer: Int)

/** Genera problemas nuevos en cada intento. Nunca da respuestas negativas ni divisiones no exactas. */
object MathGenerator {

    fun generate(difficulty: Difficulty): MathProblem = when (difficulty) {
        Difficulty.FACIL -> {
            val a = Random.nextInt(2, 16)
            val b = Random.nextInt(2, 16)
            if (Random.nextBoolean()) {
                MathProblem("$a + $b", a + b)
            } else {
                val big = maxOf(a, b)
                val small = minOf(a, b)
                MathProblem("$big − $small", big - small)
            }
        }

        Difficulty.MEDIA -> when (Random.nextInt(3)) {
            0 -> {
                val a = Random.nextInt(3, 10)
                val b = Random.nextInt(3, 10)
                MathProblem("$a × $b", a * b)
            }
            1 -> {
                val divisor = Random.nextInt(2, 10)
                val result = Random.nextInt(2, 10)
                MathProblem("${divisor * result} ÷ $divisor", result)
            }
            else -> {
                val a = Random.nextInt(10, 50)
                val b = Random.nextInt(3, 20)
                val c = Random.nextInt(1, 15)
                MathProblem("$a + $b − $c", a + b - c)
            }
        }

        Difficulty.DIFICIL -> when (Random.nextInt(4)) {
            0 -> {
                val a = Random.nextInt(4, 13)
                val b = Random.nextInt(5, 16)
                val c = Random.nextInt(10, 61)
                MathProblem("$a × $b + $c", a * b + c)
            }
            1 -> {
                val a = Random.nextInt(4, 13)
                val b = Random.nextInt(5, 16)
                val c = Random.nextInt(1, a * b)
                MathProblem("$a × $b − $c", a * b - c)
            }
            2 -> {
                val a = Random.nextInt(3, 13)
                val b = Random.nextInt(3, 13)
                val c = Random.nextInt(4, 16)
                MathProblem("($a + $b) × $c", (a + b) * c)
            }
            else -> {
                val divisor = Random.nextInt(4, 13)
                val result = Random.nextInt(4, 16)
                val c = Random.nextInt(1, 31)
                MathProblem("${divisor * result} ÷ $divisor + $c", result + c)
            }
        }

        Difficulty.EXPERTO -> when (Random.nextInt(4)) {
            0 -> {
                val a = Random.nextInt(11, 100)
                val b = Random.nextInt(3, 10)
                MathProblem("$a × $b", a * b)
            }
            1 -> {
                val a = Random.nextInt(6, 16)
                val b = Random.nextInt(1, 31)
                if (Random.nextBoolean()) {
                    MathProblem("$a × $a + $b", a * a + b)
                } else {
                    MathProblem("$a × $a − $b", a * a - b)
                }
            }
            2 -> {
                val a = Random.nextInt(5, 21)
                val b = Random.nextInt(3, 16)
                val c = Random.nextInt(11, 26)
                val d = Random.nextInt(2, 10)
                MathProblem("($a + $b) × ($c − $d)", (a + b) * (c - d))
            }
            else -> {
                val divisor = Random.nextInt(11, 26)
                val result = Random.nextInt(4, 13)
                val c = Random.nextInt(1, result + 1)
                MathProblem("${divisor * result} ÷ $divisor − $c", result - c)
            }
        }

        Difficulty.MAESTRO -> when (Random.nextInt(5)) {
            0 -> {
                val a = Random.nextInt(6, 16)
                val b = Random.nextInt(4, 13)
                val c = Random.nextInt(5, 15)
                val d = Random.nextInt(3, 11)
                val e = Random.nextInt(1, 21)
                MathProblem("$a × $b + $c × $d − $e", a * b + c * d - e)
            }
            1 -> {
                val a = Random.nextInt(5, 16)
                val b = Random.nextInt(4, 13)
                val c = Random.nextInt(5, 16)
                val d = Random.nextInt(3, 11)
                val e = Random.nextInt(1, 41)
                MathProblem("($a + $b) × ($c + $d) − $e", (a + b) * (c + d) - e)
            }
            2 -> {
                val a = Random.nextInt(4, 13)
                val b = Random.nextInt(3, 10)
                val c = Random.nextInt(3, 10)
                MathProblem("$a × $b × $c", a * b * c)
            }
            3 -> {
                val a = Random.nextInt(12, 26)
                val b = Random.nextInt(3, a)
                MathProblem("$a × $a − $b × $b", a * a - b * b)
            }
            else -> {
                val divisor = Random.nextInt(6, 16)
                val result = Random.nextInt(10, 31)
                val c = Random.nextInt(2, 13)
                val d = Random.nextInt(2, 10)
                MathProblem("${divisor * result} ÷ $divisor + $c × $d", result + c * d)
            }
        }
    }

    fun generateList(difficulty: Difficulty, count: Int): List<MathProblem> =
        List(count.coerceIn(1, SettingsStore.MAX_PROBLEMS)) { generate(difficulty) }
}

data class TimeWindow(val startMinutes: Int, val endMinutes: Int)

object ScheduleLogic {

    /** Ventana válida: [inicio, fin). Si inicio == fin se considera desactivada. */
    fun isInside(now: Calendar, window: TimeWindow): Boolean {
        if (window.startMinutes == window.endMinutes) return false
        val current = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        return if (window.startMinutes < window.endMinutes) {
            current in window.startMinutes until window.endMinutes
        } else {
            // Ventana que cruza la medianoche (por ejemplo 22:00 - 06:00).
            current >= window.startMinutes || current < window.endMinutes
        }
    }

    /** Siguiente fin de ventana en milisegundos, para desbloquear automáticamente. */
    fun endOfWindowMillis(now: Calendar, window: TimeWindow): Long {
        val current = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val cal = Calendar.getInstance().apply {
            timeInMillis = now.timeInMillis
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (current >= window.endMinutes) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        cal.set(Calendar.HOUR_OF_DAY, window.endMinutes / 60)
        cal.set(Calendar.MINUTE, window.endMinutes % 60)
        return cal.timeInMillis
    }

    fun format(hour: Int, minute: Int): String = "%02d:%02d".format(hour, minute)

    fun formatMinutes(minutes: Int): String = format(minutes / 60, minutes % 60)

    fun formatMillis(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return format(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
    }
}

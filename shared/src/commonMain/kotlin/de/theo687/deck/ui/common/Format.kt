package de.theo687.deck.ui.common

import kotlin.math.abs
import kotlin.math.roundToLong

/** Eine Nachkommastelle mit deutschem Komma („4,5“), ohne das JVM-spezifische String.format. */
fun oneDecimal(value: Double): String {
    val tenths = (abs(value) * 10).roundToLong()
    val sign = if (value < 0 && tenths != 0L) "-" else ""
    return "$sign${tenths / 10},${tenths % 10}"
}

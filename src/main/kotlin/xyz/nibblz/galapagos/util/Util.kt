package xyz.nibblz.galapagos.util

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.format
import kotlinx.datetime.format.Padding
import kotlinx.datetime.format.char
import net.minecraft.client.Minecraft
import net.minecraft.util.ARGB
import xyz.nibblz.galapagos.config.Config
import java.math.BigDecimal

// stealing from devcmb stealing from pe3ep part 1
// https://github.com/pe3ep/Trident/blob/master/src/main/kotlin/cc/pe3epwithyou/trident/state/MCCIState.kt
fun onIsland(): Boolean {
    val server = Minecraft.getInstance().currentServer ?: return false
    return server.ip.contains("mccisland.net", true)
}

fun formatTimeString(seconds: Int): String {
    val hours = seconds / 3600
    val minutes = (seconds / 60) - (hours * 60)

    return "${if (hours > 0) "${hours}h${if (minutes > 0) " " else ""}" else ""}${if (minutes > 0) "${minutes}m" else ""}"
}

fun formatTickString(ticks: Int): String {
    val seconds = ticks / 20
    val minutes = (seconds / 60)
    val remainingSeconds = seconds - (minutes * 60)
    val remainingTicks = ticks % 20

    return "${if (minutes < 10) "0" else ""}$minutes:${if (remainingSeconds < 10) "0" else ""}$remainingSeconds.${(remainingTicks * 50).toString().padStart(3, '0')}"
}

fun HashMap<Int, Int>.getHighest(value: Int): Int {
    return get(keys.sorted().lastOrNull { value >= it }) ?: get(keys.minOf { it })!!
}

fun HashMap<Int, Int>.getLowest(value: Int): Int {
    return get(keys.sorted().firstOrNull { value <= it }) ?: get(keys.maxOf { it })!!
}

data class Vector2(
    val x: Int,
    val y: Int
)

//fun shortenedNumberToInt(number: String): Int {
//    val input = number.uppercase()
//
//    if (input.endsWith("K")) {
//        return input.removeSuffix("K").toFloatOrNull()?.times(1000)?.toInt() ?: 0
//    }
//
//    if (input.endsWith("M")) {
//        return input.removeSuffix("M").toFloatOrNull()?.times(1000000)?.toInt() ?: 0
//    }
//
//    return number.toIntOrNull() ?: 0
//}

fun intToShortenedNumber(number: Int): String {
    if (number < 1000) return number.toString()
    return "${BigDecimal((number.toDouble() / 1000.0).toString()).stripTrailingZeros().toPlainString()}K"
}

fun secondsToTimeString(seconds: Int): String {
    val minutes = (seconds) / 60
    val seconds = (seconds) - (minutes * 60)

    return "${minutes}:${if (seconds >= 10) "" else "0"}${seconds}"
}

fun percentageToColor(percent: Double): Int {
    return if (percent >= 0.5) {
        ARGB.color((-255 * ((percent - 0.5) * 2.0)).toInt() + 255, 255, 0)
    } else {
        ARGB.color(255, (255 * ((percent - 0.5) * 2.0)).toInt() + 255, 0)
    }
}

// devcmb pulled this up by typing in the github url for the specific file its in
// 600 hours of tree tumblers does this to you
/** Gets the ordinal suffix for [num] **/
fun getOrdinalSuffix(num: Int): String {
    if (num % 100 in 11..13) return "th"
    return when (num % 10) {
        1 -> "st"
        2 -> "nd"
        3 -> "rd"
        else -> "th"
    }
}

fun LocalDateTime.getTimeString() =
    if (!Config.values::twentyFourHourTime.get()) {
        time.format(LocalTime.Format {
            amPmHour(Padding.NONE)
            char(':')
            minute()
            char(':')
            second()
            char(' ')
            amPmMarker("AM", "PM")
        })
    } else {
        time.toString()
    }

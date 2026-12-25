package fr.meltech.aerofiles.data

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val frSymbols = DecimalFormatSymbols(Locale.FRANCE)
private fun fr(pattern: String) = DecimalFormat(pattern, frSymbols)
private val decimal = fr("#,##0.#")
private val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE)
private val shortDateFormat = SimpleDateFormat("d MMM yyyy 'à' HH:mm", Locale.FRANCE)
private val longDateFormat = SimpleDateFormat("EEEE d MMMM yyyy, HH:mm:ss", Locale.FRANCE)

/** Taille lisible, en unités françaises (octets, Ko, Mo, Go, To). */
fun formatSize(bytes: Long): String {
    if (bytes < 1024) return "$bytes octet${if (bytes > 1) "s" else ""}"
    val units = listOf("Ko", "Mo", "Go", "To")
    var value = bytes.toDouble() / 1024
    var unit = 0
    while (value >= 1024 && unit < units.lastIndex) {
        value /= 1024
        unit++
    }
    val pattern = if (value >= 100) fr("#,##0") else decimal
    return "${pattern.format(value)} ${units[unit]}"
}

fun formatSizeWithBytes(bytes: Long): String =
    if (bytes < 1024) formatSize(bytes) else "${formatSize(bytes)} (${fr("#,##0").format(bytes)} octets)"

fun formatDate(millis: Long): String = synchronized(dateFormat) { dateFormat.format(Date(millis)) }

fun formatLongDate(millis: Long): String =
    synchronized(longDateFormat) { longDateFormat.format(Date(millis)).replaceFirstChar { it.uppercase() } }

fun pluralize(count: Int, singular: String, plural: String = singular + "s") =
    "$count ${if (count > 1) plural else singular}"

/** Date courte, comme « 20 déc. 2026 à 08:00 ». */
fun formatShortDate(millis: Long): String = synchronized(shortDateFormat) { shortDateFormat.format(Date(millis)) }

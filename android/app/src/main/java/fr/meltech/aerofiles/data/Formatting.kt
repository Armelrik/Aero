package fr.meltech.aerofiles.data

import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val decimal = DecimalFormat("#,##0.##")
private val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE)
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
    val pattern = if (value >= 100) DecimalFormat("#,##0") else if (value >= 10) DecimalFormat("#,##0.#") else decimal
    return "${pattern.format(value)} ${units[unit]}"
}

fun formatSizeWithBytes(bytes: Long): String =
    if (bytes < 1024) formatSize(bytes) else "${formatSize(bytes)} (${DecimalFormat("#,##0").format(bytes)} octets)"

fun formatDate(millis: Long): String = synchronized(dateFormat) { dateFormat.format(Date(millis)) }

fun formatLongDate(millis: Long): String =
    synchronized(longDateFormat) { longDateFormat.format(Date(millis)).replaceFirstChar { it.uppercase() } }

fun pluralize(count: Int, singular: String, plural: String = singular + "s") =
    "$count ${if (count > 1) plural else singular}"

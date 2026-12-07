package app.xijian.still.domain

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object TimeUtils {
    private val zh = Locale.SIMPLIFIED_CHINESE
    private val weekFmt = DateTimeFormatter.ofPattern("EEE", zh)
    private val monthDayFmt = DateTimeFormatter.ofPattern("M月d日", zh)
    private val fullFmt = DateTimeFormatter.ofPattern("M月d日 EEEE", zh)
    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm", zh)

    fun zone(): ZoneId = ZoneId.systemDefault()

    fun dayKey(epochMillis: Long, zone: ZoneId = zone()): String =
        Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate().toString()

    fun dayKey(date: LocalDate): String = date.toString()

    fun startOfDay(date: LocalDate, zone: ZoneId = zone()): Long =
        date.atStartOfDay(zone).toInstant().toEpochMilli()

    fun startOfToday(now: Long = System.currentTimeMillis(), zone: ZoneId = zone()): Long {
        val date = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        return startOfDay(date, zone)
    }

    fun startOfWeek(now: Long = System.currentTimeMillis(), zone: ZoneId = zone()): Long {
        val date = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val monday = date.minusDays((date.dayOfWeek.value - 1).toLong())
        return startOfDay(monday, zone)
    }

    fun startOfMonth(now: Long = System.currentTimeMillis(), zone: ZoneId = zone()): Long {
        val date = Instant.ofEpochMilli(now).atZone(zone).toLocalDate().withDayOfMonth(1)
        return startOfDay(date, zone)
    }

    fun endOfDay(date: LocalDate, zone: ZoneId = zone()): Long =
        startOfDay(date.plusDays(1), zone)

    fun formatClock(millis: Long): String {
        val totalSec = (millis / 1000L).coerceAtLeast(0L)
        val h = totalSec / 3600L
        val m = (totalSec % 3600L) / 60L
        val s = totalSec % 60L
        return if (h > 0) {
            "%d:%02d:%02d".format(h, m, s)
        } else {
            "%02d:%02d".format(m, s)
        }
    }

    fun formatDurationZh(millis: Long): String {
        val totalMin = (millis / 60000L).coerceAtLeast(0L)
        val h = totalMin / 60L
        val m = totalMin % 60L
        return when {
            h > 0 && m > 0 -> "${h}小时${m}分钟"
            h > 0 -> "${h}小时"
            m > 0 -> "${m}分钟"
            else -> {
                val sec = (millis / 1000L).coerceAtLeast(0L)
                if (sec > 0) "${sec}秒" else "0分钟"
            }
        }
    }

    fun formatDurationShort(millis: Long): String {
        val totalMin = (millis / 60000L).coerceAtLeast(0L)
        val h = totalMin / 60L
        val m = totalMin % 60L
        return when {
            h > 0 && m > 0 -> "${h}时${m}分"
            h > 0 -> "${h}小时"
            else -> "${m}分钟"
        }
    }

    fun greeting(now: Long = System.currentTimeMillis(), zone: ZoneId = zone()): String {
        val hour = Instant.ofEpochMilli(now).atZone(zone).hour
        return when (hour) {
            in 5..10 -> "早安"
            in 11..13 -> "午安"
            in 14..17 -> "下午好"
            in 18..22 -> "晚上好"
            else -> "夜深了"
        }
    }

    fun todayLong(now: Long = System.currentTimeMillis(), zone: ZoneId = zone()): String {
        val date = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        return date.format(fullFmt)
    }

    fun weekLabel(date: LocalDate): String = date.format(weekFmt)
    fun monthDay(date: LocalDate): String = date.format(monthDayFmt)
    fun clockOf(epoch: Long, zone: ZoneId = zone()): String =
        Instant.ofEpochMilli(epoch).atZone(zone).format(timeFmt)

    fun daysInMonth(yearMonth: YearMonth): Int = yearMonth.lengthOfMonth()
}

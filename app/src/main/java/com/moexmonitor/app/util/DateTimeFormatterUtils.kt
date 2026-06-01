package com.moexmonitor.app.util

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

fun convertMillisToDateString(millis: Long): String {
    val formatter = DateTimeFormatter.ofPattern("dd/MM HH:mm", Locale.getDefault())

    return Instant.ofEpochMilli(millis)
        .atZone(ZoneId.systemDefault())
        .format(formatter)
}


package dev.serephus.everlock.ui.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun Long.toShortDate(): String =
    SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(this))

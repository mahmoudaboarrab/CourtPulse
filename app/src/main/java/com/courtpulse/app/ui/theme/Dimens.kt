package com.courtpulse.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/** Spacing tokens (Tailwind `gutter-*`, `page-margin`, `section`). */
object CpSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val section = 24.dp
    val page = 16.dp
}

/** Radius tokens (Tailwind `rounded-sm/md/lg/xl/full`). */
object CpShapes {
    val sm = RoundedCornerShape(8.dp)
    val md = RoundedCornerShape(12.dp)
    val lg = RoundedCornerShape(16.dp)
    val xl = RoundedCornerShape(24.dp)
    val full = RoundedCornerShape(percent = 50)
    val sheet = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
}

/** `duration-state-change` = 100ms ease-out. */
const val CP_STATE_CHANGE_MS = 100

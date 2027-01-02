package com.example.f1widget.widget

import androidx.annotation.DrawableRes
import com.example.f1widget.R

// shortcut: teammates share a team helmet; edit when a driver changes team.
@DrawableRes
internal fun extraHelmetRes(driverId: String?): Int? = when (driverId) {
    "arvid_lindblad", "tsunoda" -> R.drawable.helmet_team_racingbulls
    "ryo_hirakawa", "rafael_camara" -> R.drawable.helmet_team_haas
    else -> null
}

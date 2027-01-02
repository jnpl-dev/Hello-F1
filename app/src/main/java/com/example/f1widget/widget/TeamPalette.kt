package com.example.f1widget.widget

data class TeamPalette(
    val primary: Int,
    val secondary: Int,
    val deep: Int,
    val tint: Int,
    val onPrimary: Int = Pal.Text
)

private val TeamPalettes = mapOf(
    "ferrari" to TeamPalette(0xFFE80020.toInt(), 0xFFFFD700.toInt(), 0xFF5A0A13.toInt(), 0xFFFFB3B3.toInt()),
    "mclaren" to TeamPalette(0xFFFF8000.toInt(), 0xFFFFE0B3.toInt(), 0xFF5C2C00.toInt(), 0xFFFFC078.toInt()),
    "red_bull" to TeamPalette(0xFF3671C6.toInt(), 0xFFFFB81C.toInt(), 0xFF142B52.toInt(), 0xFF8FB8FF.toInt()),
    "mercedes" to TeamPalette(0xFF27F4D2.toInt(), 0xFFE8FFF9.toInt(), 0xFF0A4A42.toInt(), 0xFF7DF7E4.toInt(), Pal.Bg),
    "aston_martin" to TeamPalette(0xFF00665E.toInt(), 0xFFCEDC00.toInt(), 0xFF002B27.toInt(), 0xFF5EEAD4.toInt()),
    "alpine" to TeamPalette(0xFF0090FF.toInt(), 0xFFFF87BC.toInt(), 0xFF002F5C.toInt(), 0xFF8FD3FF.toInt()),
    "williams" to TeamPalette(0xFF64C4FF.toInt(), 0xFF005AFF.toInt(), 0xFF0F3552.toInt(), 0xFFB8E6FF.toInt()),
    "rb" to TeamPalette(0xFF6692FF.toInt(), 0xFFFFFFFF.toInt(), 0xFF1B2A66.toInt(), 0xFFB3C7FF.toInt()),
    "audi" to TeamPalette(0xFFF50537.toInt(), 0xFFC8CED4.toInt(), 0xFF4A0A17.toInt(), 0xFFFF9AAE.toInt()),
    "haas" to TeamPalette(0xFFE6002B.toInt(), 0xFFFFFFFF.toInt(), 0xFF4A0010.toInt(), 0xFFFF9AAE.toInt()),
    "cadillac" to TeamPalette(0xFFD0D3DA.toInt(), 0xFFE5C158.toInt(), 0xFF2A2C33.toInt(), 0xFFF2F3F7.toInt(), Pal.Bg)
)

private val DriverAccents = mapOf(
    "hamilton" to 0xFFFFD700.toInt(),
    "leclerc" to 0xFFFFB3B3.toInt(),
    "max_verstappen" to 0xFFFF8A3D.toInt(),
    "hadjar" to 0xFF9CC2FF.toInt(),
    "norris" to 0xFFFFE0B3.toInt(),
    "piastri" to 0xFFFFBE73.toInt(),
    "russell" to 0xFF7DF7E4.toInt(),
    "antonelli" to 0xFFC8FFF7.toInt(),
    "alonso" to 0xFFCEDC00.toInt(),
    "stroll" to 0xFF5EEAD4.toInt(),
    "gasly" to 0xFFFF87BC.toInt(),
    "colapinto" to 0xFF8FD3FF.toInt(),
    "albon" to 0xFFB8E6FF.toInt(),
    "sainz" to 0xFFFFFFFF.toInt(),
    "lawson" to 0xFFFFFFFF.toInt(),
    "arvid_lindblad" to 0xFFB3C7FF.toInt(),
    "hulkenberg" to 0xFFF2F3F7.toInt(),
    "bortoleto" to 0xFFFF9AAE.toInt(),
    "bearman" to 0xFFFFFFFF.toInt(),
    "camara" to 0xFFFF9AAE.toInt(),
    "rafael_camara" to 0xFFFF9AAE.toInt(),
    "perez" to 0xFFE5C158.toInt(),
    "bottas" to 0xFFF2F3F7.toInt()
)

private val TeamCodes = mapOf(
    "red_bull" to "RBR",
    "ferrari" to "FER",
    "mercedes" to "MER",
    "mclaren" to "MCL",
    "aston_martin" to "AMR",
    "alpine" to "ALP",
    "williams" to "WIL",
    "rb" to "VRB",
    "audi" to "AUD",
    "haas" to "HAA",
    "cadillac" to "CAD"
)

fun teamPalette(constructorId: String?): TeamPalette =
    TeamPalettes[constructorId] ?: TeamPalette(
        Pal.Blue, Pal.Gold, Pal.DeepBlue, Pal.LightBlue
    )

fun driverPalette(driverId: String?, constructorId: String?): TeamPalette {
    val team = teamPalette(constructorId)
    val accent = DriverAccents[driverId] ?: team.tint
    return team.copy(tint = accent)
}

fun teamCode(constructorId: String?, fallbackName: String = "TMT"): String =
    TeamCodes[constructorId] ?: fallbackName.take(3).uppercase()

fun heroColor(palette: TeamPalette): Int {
    val r = (palette.primary shr 16) and 0xFF
    val g = (palette.primary shr 8) and 0xFF
    val b = palette.primary and 0xFF
    val luminance = (0.299 * r + 0.587 * g + 0.114 * b) / 255.0
    return if (luminance > 0.62) palette.deep else palette.primary
}

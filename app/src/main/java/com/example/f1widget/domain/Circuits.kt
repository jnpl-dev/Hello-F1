package com.example.f1widget.domain

import com.example.f1widget.data.Race

/** The bundled calendar has race names only, so map them to Jolpica circuit ids. */
private val circuitByRaceName = mapOf(
    "Bahrain" to "bahrain", "Saudi Arabian" to "jeddah", "Australian" to "albert_park",
    "Japanese" to "suzuka", "Chinese" to "shanghai", "Miami" to "miami",
    "Canadian" to "villeneuve", "Monaco" to "monaco", "Portuguese" to "portimao",
    "British" to "silverstone", "Austrian" to "red_bull_ring", "Belgian" to "spa",
    "Hungarian" to "hungaroring", "Italian" to "monza", "Spanish" to "madring",
    "Azerbaijan" to "baku", "Turkish" to "istanbul", "Singapore" to "marina_bay",
    "United States" to "americas", "Mexico City" to "rodriguez", "Sao Paulo" to "interlagos",
    "Las Vegas" to "vegas", "Qatar" to "losail", "Abu Dhabi" to "yas_marina"
)

fun circuitKey(race: Race): String? =
    race.circuit?.circuitId ?: circuitByRaceName[race.raceName.removeSuffix(" Grand Prix")]

private val countryByCircuit = mapOf(
    "bahrain" to "BH", "jeddah" to "SA", "albert_park" to "AU", "suzuka" to "JP",
    "shanghai" to "CN", "miami" to "US", "villeneuve" to "CA", "monaco" to "MC",
    "portimao" to "PT", "silverstone" to "GB", "red_bull_ring" to "AT", "spa" to "BE",
    "hungaroring" to "HU", "monza" to "IT", "madring" to "ES", "catalunya" to "ES",
    "baku" to "AZ", "istanbul" to "TR", "marina_bay" to "SG", "americas" to "US",
    "rodriguez" to "MX", "interlagos" to "BR", "vegas" to "US", "losail" to "QA",
    "yas_marina" to "AE", "imola" to "IT", "zandvoort" to "NL"
)

/** Emoji flag (regional indicator letters), or null for an unknown circuit. */
fun flagOf(race: Race): String? = countryByCircuit[circuitKey(race)]
    ?.map { String(Character.toChars(0x1F1E6 + (it - 'A'))) }?.joinToString("")

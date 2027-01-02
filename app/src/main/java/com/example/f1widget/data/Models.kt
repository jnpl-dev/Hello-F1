package com.example.f1widget.data

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

@Serializable
data class F1Response(
    @SerialName("MRData") val mrData: MRData
)

@Serializable
data class MRData(
    val xmlns: String? = null,
    val series: String? = null,
    val url: String? = null,
    val limit: String? = null,
    val offset: String? = null,
    val total: String? = null,
    @SerialName("RaceTable") val raceTable: RaceTable? = null,
    @SerialName("StandingsTable") val standingsTable: StandingsTable? = null
)

@Serializable
data class RaceTable(
    val season: String,
    val round: String? = null,
    @SerialName("Races") val races: List<Race> = emptyList()
)

@Serializable
data class Race(
    val season: String,
    val round: String,
    val url: String? = null,
    val raceName: String,
    @SerialName("Circuit") val circuit: Circuit? = null,
    val date: String,
    val time: String? = null,
    @SerialName("FirstPractice") val firstPractice: Session? = null,
    @SerialName("SecondPractice") val secondPractice: Session? = null,
    @SerialName("ThirdPractice") val thirdPractice: Session? = null,
    @SerialName("Qualifying") val qualifying: Session? = null,
    @SerialName("Sprint") val sprint: Session? = null,
    @SerialName("SprintQualifying") val sprintQualifying: Session? = null,
    @SerialName("SprintShootout") val sprintShootout: Session? = null,
    @SerialName("Results") val results: List<RaceResult> = emptyList(),
    @SerialName("QualifyingResults") val qualifyingResults: List<QualifyingResult> = emptyList(),
    @Transient val startDate: String? = null
)

@Serializable
data class Session(
    val date: String,
    val time: String? = null
)

@Serializable
data class Circuit(
    val circuitId: String,
    val url: String? = null,
    val circuitName: String,
    @SerialName("Location") val location: Location
)

@Serializable
data class Location(
    val lat: String? = null,
    @SerialName("long") val longitude: String? = null,
    val locality: String? = null,
    val country: String? = null
)

@Serializable
data class Driver(
    val driverId: String,
    val permanentNumber: String? = null,
    val code: String? = null,
    val url: String? = null,
    val givenName: String,
    val familyName: String,
    val dateOfBirth: String? = null,
    val nationality: String? = null
)

/** Jolpica appends "F1 Team" to some names; drop it for display. */
object TeamNameSerializer : KSerializer<String> {
    override val descriptor = PrimitiveSerialDescriptor("TeamName", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): String = decoder.decodeString().removeSuffix(" F1 Team")
    override fun serialize(encoder: Encoder, value: String) = encoder.encodeString(value)
}

@Serializable
data class Constructor(
    val constructorId: String,
    val url: String? = null,
    @Serializable(with = TeamNameSerializer::class) val name: String,
    val nationality: String? = null
)

@Serializable
data class StandingsTable(
    val season: String,
    val round: String? = null,
    @SerialName("StandingsLists") val standingsLists: List<StandingsList> = emptyList()
)

@Serializable
data class StandingsList(
    val season: String? = null,
    val round: String? = null,
    @SerialName("DriverStandings") val driverStandings: List<DriverStanding> = emptyList(),
    @SerialName("ConstructorStandings") val constructorStandings: List<ConstructorStanding> = emptyList()
)

@Serializable
data class DriverStanding(
    val position: String? = null,
    val positionText: String,
    val points: String,
    val wins: String,
    @SerialName("Driver") val driver: Driver,
    @SerialName("Constructors") val constructors: List<Constructor> = emptyList()
) {
    /** Jolpica lists constructors in order driven; the last one is the current team. */
    val currentConstructor: Constructor? get() = constructors.lastOrNull()
}

@Serializable
data class ConstructorStanding(
    val position: String? = null,
    val positionText: String,
    val points: String,
    val wins: String,
    @SerialName("Constructor") val constructor: Constructor
)

@Serializable
data class RaceResult(
    val number: String? = null,
    val position: String,
    val positionText: String? = null,
    val points: String,
    @SerialName("Driver") val driver: Driver,
    @SerialName("Constructor") val constructor: Constructor,
    val grid: String? = null,
    val laps: String? = null,
    val status: String? = null,
    @SerialName("Time") val time: RaceTime? = null,
    @SerialName("FastestLap") val fastestLap: FastestLap? = null
)

@Serializable
data class RaceTime(
    val millis: String? = null,
    val time: String? = null
)

@Serializable
data class FastestLap(
    val rank: String? = null,
    val lap: String? = null,
    @SerialName("Time") val time: RaceTime? = null
)

@Serializable
data class QualifyingResult(
    val number: String? = null,
    val position: String,
    @SerialName("Driver") val driver: Driver,
    @SerialName("Constructor") val constructor: Constructor,
    @SerialName("Q1") val q1: String? = null,
    @SerialName("Q2") val q2: String? = null,
    @SerialName("Q3") val q3: String? = null
)

@Serializable
data class WeatherResponse(
    val hourly: HourlyWeather? = null
)

@Serializable
data class HourlyWeather(
    val time: List<String?> = emptyList(),
    @SerialName("temperature_2m") val temperature2m: List<Double?> = emptyList(),
    @SerialName("precipitation_probability") val precipitationProbability: List<Double?> = emptyList(),
    @SerialName("weather_code") val weatherCode: List<Int?> = emptyList()
)

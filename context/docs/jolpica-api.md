# Jolpica-F1 API (checked December 2026)
Base: https://api.jolpi.ca/ergast/f1/
Sources: https://github.com/jolpica/jolpica-f1/tree/main/docs
Non-commercial use only (data CC BY-NC-SA 4.0). No key. Custom User-Agent required.
Limits: 4 requests/s, 500/hour; HTTP 429 when exceeded. Back off and use cache.
Paths end in `.json` or `/`. Query: `limit` (default 30, max 100), `offset`.

## URLs
Verified season endpoints (fixtures fetched from `2026/`):
- {season}/races.json
- {season}/driverstandings.json
- {season}/constructorstandings.json
- {season}/last/results.json (results of the last race)
- {season}/last/qualifying.json (qualifying of the last race)
Other documented paths:
- current/next.json
- current/driverstandings.json
- current/constructorstandings.json
- current/last/results.json
- current/next/qualifying.json
Note: `last/...` is the last race; `current/next/qualifying.json` is qualifying for the next race.

## Rules
- ALL numbers are JSON strings ("points": "61"). Parse with toDoubleOrNull (points can be decimal).
- Lists (`Races`, `StandingsLists`) may be empty. Never index [0] without checking.
- Key casing is exact: MRData, RaceTable, Races, Circuit, Location, FirstPractice.

## Race object (season/races.json, current/next.json)
Path: MRData.RaceTable.Races[0]
Always: season, round, raceName, Circuit, date (YYYY-MM-DD)
Optional: time ("15:00:00Z"), url, FirstPractice, SecondPractice, ThirdPractice,
Qualifying, Sprint, SprintQualifying, SprintShootout (2023 only). Each is {date, time};
treat time as optional (present on all sessions in the 2026 sample).
2026 sprint weekends use Sprint + SprintQualifying (no SprintShootout).
`url` was present on every 2026 race.
Circuit: circuitId, circuitName, Location, optional url.
Location: lat, long, locality, country.
```json
{"MRData":{"RaceTable":{"season":"2024","Races":[{
 "season":"2024","round":"1","raceName":"Bahrain Grand Prix",
 "Circuit":{"circuitId":"bahrain","circuitName":"Bahrain International Circuit",
   "Location":{"lat":"26.0325","long":"50.5106","locality":"Sakhir","country":"Bahrain"}},
 "date":"2024-03-02","time":"15:00:00Z",
 "FirstPractice":{"date":"2024-02-29","time":"11:30:00Z"},
 "Qualifying":{"date":"2024-03-01","time":"16:00:00Z"}}]}}}
```
Note: longitude is `long`. Build the instant as "${date}T${time}".

## Driver standings
Path: MRData.StandingsTable.StandingsLists[0].DriverStandings[]
position (OPTIONAL), positionText, points, wins,
Driver{driverId, givenName, familyName, code?, permanentNumber?, url?, dateOfBirth?, nationality?},
Constructors[]{constructorId, name, url?, nationality?}  (use the last entry as current team;
2026 sample has a driver with two entries, e.g. lawson: RB F1 Team -> Red Bull)

## Constructor standings
Path: MRData.StandingsTable.StandingsLists[0].ConstructorStandings[]
position (OPTIONAL), positionText, points, wins,
Constructor{constructorId, name, url?, nationality?}
The docs table misspells "positonText"; the JSON key is positionText.

## Results and qualifying (confirmed against the saved 2026 JSON)
- Results: MRData.RaceTable.Races[0].Results[] with position, points, Driver, Constructor.
  Optional/observed extras: number, positionText, grid, laps, status,
  Time{millis, time}, FastestLap{rank, lap, Time{time}}.
- Qualifying: MRData.RaceTable.Races[0].QualifyingResults[] with position, Driver, Constructor.
  Optional/observed: number, Q1?, Q2?, Q3?. Q values can be JSON null or "" (the 2026 sample
  has a position with Q2 ""), so treat null and empty string as missing.
- RaceTable for these has season, round, Races; each Race has season, round, url,
  raceName, Circuit, date, time.

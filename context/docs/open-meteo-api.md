# Open-Meteo forecast (checked December 2026)
Docs: https://open-meteo.com/en/docs
No key for non-commercial use. Credit "Weather data by Open-Meteo.com" in the app.

GET https://api.open-meteo.com/v1/forecast?latitude={lat}&longitude={long}&hourly=temperature_2m,precipitation_probability,weather_code&timezone=GMT&forecast_days=16

Response: hourly.time[], hourly.temperature_2m[], hourly.precipitation_probability[], hourly.weather_code[]
Arrays share indexes. Times look like "2027-03-07T04:00" (no Z; they are GMT).
Pick the hour matching the session start. If the date is beyond the forecast, hide weather.
Treat array values as nullable.

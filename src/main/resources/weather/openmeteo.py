import json
import openmeteo_requests
import pandas as pd
import requests_cache
from retry_requests import retry
from datetime import datetime, timezone

# Setup the Open-Meteo API client with cache and retry on error
cache_session = requests_cache.CachedSession('.cache', expire_after=-1)
retry_session = retry(cache_session, retries=5, backoff_factor=0.2)
openmeteo = openmeteo_requests.Client(session=retry_session)

url = "https://archive-api.open-meteo.com/v1/archive"
params = {
    "latitude": 59.90,
    "longitude": 10.62,
    "start_date": "2024-10-01",
    "end_date":   "2024-11-01",
    "hourly": "precipitation",
}

responses = openmeteo.weather_api(url, params=params)

# First (and only) location in this request
response = responses[0]
hourly = response.Hourly()

# Build hourly time axis (UTC ISO-8601 strings)
times = pd.date_range(
    start=pd.to_datetime(hourly.Time(), unit="s", utc=True),
    end=pd.to_datetime(hourly.TimeEnd(), unit="s", utc=True),
    freq=pd.Timedelta(seconds=hourly.Interval())
).strftime("%Y-%m-%dT%H:%M:%SZ").tolist()

# Precipitation values (NumPy -> list for JSON)
precip = hourly.Variables(0).ValuesAsNumpy().tolist()

# JSON-serializable payload
out = {
    "generated_at": datetime.now(timezone.utc).isoformat(),
    "query": params,
    "location": {
        "latitude": response.Latitude(),
        "longitude": response.Longitude(),
        "elevation_m": response.Elevation(),
        "utc_offset_seconds": response.UtcOffsetSeconds()
    },
    "hourly": {
        "time": times,
        "precipitation_mm": precip
    }
}

# Write file
outfile = f"openmeteo_precip_{params['start_date']}_{params['end_date']}_{params['latitude']}_{params['longitude']}.json"
with open(outfile, "w", encoding="utf-8") as f:
    json.dump(out, f, ensure_ascii=False, indent=2)

print(f"Wrote {outfile} with {len(times)} hours.")

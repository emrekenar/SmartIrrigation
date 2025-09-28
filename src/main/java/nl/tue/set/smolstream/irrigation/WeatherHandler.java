package nl.tue.set.smolstream.irrigation;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;

import nl.tue.set.smolstream.irrigation.data.City;
import nl.tue.set.smolstream.irrigation.data.TsDouble;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class WeatherHandler {

    private long checkEveryNsecs;
    private long lastCheck;
    private HashMap<String, City> cityData;
    private HashMap<String, List<TsDouble>> precipitationData = new HashMap<>();
    private int latestPrecipIndex = -1;
    private HashMap<String, TsDouble> latestPrecip = new HashMap<>();

    private static final Path WEATHER_DIR = Paths.get("src/main/resources/weather/");
    private static final ObjectMapper JSON = new ObjectMapper();

    public WeatherHandler(long weatherTickS, long startTs, HashMap<String, City> cityData) {
        this.checkEveryNsecs = weatherTickS;
        this.cityData = cityData;
        fetchPrecipFromJson();
    }

    public HashMap<String, TsDouble> getPrecip(long from, long to, InfluxHandler influxHandler) {

        // update latest precipitation data if needed
        if (latestPrecipIndex == -1 || to - lastCheck >= checkEveryNsecs) {
            if (latestPrecipIndex == -1) {
                latestPrecipIndex = 0;
            } else {
                latestPrecipIndex++;
            }

            for (String city : precipitationData.keySet()) {
                List<TsDouble> arr = precipitationData.get(city);
                if (latestPrecipIndex < arr.size()) {
                    TsDouble v = arr.get(latestPrecipIndex);
                    latestPrecip.put(city, v);
                    lastCheck = Math.max(lastCheck, v.ts);

                    // write to influxDB
                    influxHandler.writePrecipitation(city, v);
                }
            }

            // // debug print
            // System.out.println("[WeatherHandler] updated latest precipitation to index " + latestPrecipIndex + " at ts " + lastCheck);
        }
        return latestPrecip;
    }

    // round to 2 decimals to match coords like 51.53, -0.27
    private static String key(double lat, double lon) {
        return String.format(Locale.US, "%.2f,%.2f", lat, lon);
    }

    private void fetchPrecipFromJson() {

        // read all JSONs once and index by query (lat,lon)
        Map<String, Path> byLatLon;
        try (Stream<Path> files = Files.list(WEATHER_DIR)) {
            byLatLon = files
                .filter(p -> p.toString().endsWith(".json"))
                .collect(Collectors.toMap(
                    p -> {
                        try (InputStream in = Files.newInputStream(p)) {
                            JsonNode root = JSON.readTree(in);
                            double qLat = root.path("query").path("latitude").asDouble(Double.NaN);
                            double qLon = root.path("query").path("longitude").asDouble(Double.NaN);
                            return key(qLat, qLon);
                        } catch (IOException e) {
                            throw new UncheckedIOException(e);
                        }
                    },
                    p -> p
                ));
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to list weather dir: " + WEATHER_DIR, e);
        }

        // for each city, find its file by query coords and extract precipitation_mm
        for (Map.Entry<String, City> entry : cityData.entrySet()) {
            String city = entry.getKey();
            City cityInfo = entry.getValue();
            double lat = cityInfo.getLatitude();
            double lon = cityInfo.getLongitude();
            Path file = byLatLon.get(key(lat, lon));

            if (file == null) {
                System.err.println("No JSON found for " + city + " at " + lat + "," + lon);
                continue;
            }

            try (InputStream in = Files.newInputStream(file)) {
                JsonNode root = JSON.readTree(in);
                JsonNode timeArr = root.path("hourly").path("time");
                JsonNode arr = root.path("hourly").path("precipitation_mm");
                if (!arr.isArray()) {
                    System.err.println("No 'hourly.precipitation_mm' array in " + file.getFileName());
                    continue;
                }

                List<TsDouble> values = new ArrayList<>(((ArrayNode) arr).size());
                for (int i = 0; i < arr.size(); ++i) {
                    String tsStr = timeArr.get(i).asText();
                    long ts = LocalDateTime.parse(tsStr, DateTimeFormatter.ISO_DATE_TIME)
                        .toEpochSecond(ZoneOffset.UTC);  // use UTC to match weather API
                    values.add(new TsDouble(ts, arr.get(i).asDouble()));
                }
                precipitationData.put(city, values);
                
            } catch (IOException e) {
                throw new UncheckedIOException("Failed to read " + file, e);
            }

        }
    }
}

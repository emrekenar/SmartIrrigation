package nl.tue.set.smolstream.irrigation;

import java.util.HashMap;
import java.util.Map.Entry;

import nl.tue.set.smolstream.irrigation.data.City;
import nl.tue.set.smolstream.irrigation.data.Field;
import nl.tue.set.smolstream.irrigation.data.TsDouble;

// mock model to mimic moisture sensor measurements
public final class SensorDataGenerator {

    public long checkEveryNsecs = 300;
    public long lastCheck = 0;

    // actual moisture values
    HashMap<String, Double> moistureMap = new HashMap<>();
    // sampled noisy data
    HashMap<String, TsDouble> latestMeasurements = new HashMap<>();

    public final Params params;

    HashMap<String, Field> fields;
    HashMap<String, String> fieldCityMap;
    HashMap<String, City> cities;
    InfluxHandler influxHandler;

    // tune parameters as needed
    public static final class Params {
        public final double min;  // min allowed moisture value
        public final double max;  // max allowed moisture value
        public final double cPrecip;  // effect of precipitation on moisture increase
        public final double cIrrig;  // effect of irrigation on moisture increase
        public final double cUptake;  // effect of plant uptake/absorption on moisture decrease
        public final double noiseMax;  // max noise to add to moisture measurements

        public Params(double min, double max, double cPrecip, double cIrrig, double cUptake, double noiseMax) {
            this.min = min; this.max = max;
            this.cPrecip = cPrecip; this.cIrrig = cIrrig; this.cUptake = cUptake;
            this.noiseMax = noiseMax;
        }
        public Params() {
            this.min = 0.0; this.max = 1.0;
            this.cPrecip = 1e-5; this.cIrrig = 2e-5; this.cUptake = 2e-6;
            this.noiseMax = 1e-1;
        }
    }

    public SensorDataGenerator(double initialMoisture, long startTs, long sensorTickS, 
            HashMap<String, Field> fields, HashMap<String, String> fieldCityMap, HashMap<String, City> cities, InfluxHandler influxHandler) {

        lastCheck = startTs;
        checkEveryNsecs = sensorTickS;

        this.fields = fields;
        this.fieldCityMap = fieldCityMap;
        this.cities = cities;
        this.influxHandler = influxHandler;

        this.params = new Params();

        // initialize moisture and latest measurement per field
        for (String field : fields.keySet()) {
            moistureMap.put(field, initialMoisture);
            setLatestMeasurement(field, startTs);
            lastCheck = startTs;
        }
    }

    public HashMap<String, TsDouble> step(long from, long to,
            HashMap<String, TsDouble> latestPrecip, HashMap<String, Double> latestIrrig) {

        // update latest measurements per city if needed
        if (to - lastCheck >= checkEveryNsecs) {
            for (String field : latestMeasurements.keySet()) {
                setLatestMeasurement(field, to);
            }
            lastCheck = to;
        }

        // update moisture per city
        for (Entry<String, Double> e : moistureMap.entrySet()) {
            String field = e.getKey();
            String city = fieldCityMap.get(field);
            double prevMoisture = e.getValue();
            double newMoisture = prevMoisture
                + (params.cPrecip * latestPrecip.get(city).value
                + params.cIrrig * latestIrrig.get(field)
                - params.cUptake) * (to - from);
            newMoisture = Math.max(params.min, Math.min(params.max, newMoisture));
            moistureMap.put(field, newMoisture);
        }


        return latestMeasurements;
    }

    private void setLatestMeasurement(String field, long ts) {
        double noisySample = addNoise(moistureMap.get(field));
        TsDouble measurement = new TsDouble(ts, noisySample);
        latestMeasurements.put(field, measurement);

        // write to influxDB
        influxHandler.writeSoilMoisture(field, measurement);
        // System.out.println("[SensorDataGenerator] updated latest measurement for field " + field + " at ts " + ts + " to " + String.format("%.4f", measurement.value));
    }

    private double addNoise(double val) {
        double noise = (Math.random() * 2 - 1.0) * params.noiseMax;
        return Math.max(params.min, Math.min(params.max, val + noise));
    }
}

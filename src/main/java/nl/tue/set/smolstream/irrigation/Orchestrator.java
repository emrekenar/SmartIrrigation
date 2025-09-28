package nl.tue.set.smolstream.irrigation;

import java.time.Instant;
import java.util.HashMap;

import nl.tue.set.smolstream.irrigation.data.City;
import nl.tue.set.smolstream.irrigation.data.Config;
import nl.tue.set.smolstream.irrigation.data.Field;
import nl.tue.set.smolstream.irrigation.data.TsDouble;

public class Orchestrator {

    public void run() throws Exception {

        // config
        boolean deleteInfluxFinally = true; // whether to delete the influxDB data at the end of the run

        // -------- A) INITIALIZATION
        
        // read config from OWL file
        OwlReader owlReader = new OwlReader();
        HashMap<String, City> cityData = owlReader.getCityData();
        HashMap<String, Field> fieldData = owlReader.getFieldData(cityData);
        HashMap<String, String> fieldCityMap = owlReader.getFieldCityMap();

        Config config = owlReader.getExperimentConfig();
        long start = config.startsAtS;
        long end = config.endsAtS;
        long tick = config.tickS;


        // initialize influxDB client
        InfluxHandler influxHandler = new InfluxHandler(deleteInfluxFinally, config.startsAtS, config.endsAtS);
        // influxHandler.smokeWriteAndList();

        // initialize moisture model
        SensorDataGenerator moistureModel = new SensorDataGenerator(0.20, config.startsAtS, config.sensorTickS, 
                fieldData, fieldCityMap, cityData, influxHandler);

        // fetch city precipitation data
        WeatherHandler wh = new WeatherHandler(config.weatherTickS, config.startsAtS, cityData);

        // initialize SMOL
        SmolRunner smol = new SmolRunner();
        smol.start();
        
        // get initial settings
        HashMap<String, Double> irrigationMap = owlReader.readIrrigationsFromSmol(smol.getModelHeap());
        HashMap<String, TsDouble> precip = wh.getPrecip(start, start, influxHandler);
        HashMap<String, TsDouble> moist = moistureModel.step(start, start, precip, irrigationMap);


        // -------- B) LOOP

        for (long i = start; i < end; i += tick) {
            long from = i;
            long to = i + tick;

            // 1. tick and update irrigation from Smol
            smol.tick();
            irrigationMap = owlReader.readIrrigationsFromSmol(smol.getModelHeap());

            // 2. write to influx: fetch weather + compute moisture
            precip = wh.getPrecip(from, to, influxHandler);
            moist = moistureModel.step(from, to, precip, irrigationMap);

            // 3. debug print
            System.out.println("Time: " + Instant.ofEpochSecond(i) + " | Irrigations: " + irrigationMap + " | Precip: " + precip + " | Moist. Meas.: " + moist);
        }

        // cleanup
        smol.terminate();
        influxHandler.close();

        System.out.println("Done.");
    }
}

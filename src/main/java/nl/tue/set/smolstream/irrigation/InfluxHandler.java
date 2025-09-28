package nl.tue.set.smolstream.irrigation;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Properties;

import com.influxdb.client.DeleteApi;
import com.influxdb.client.InfluxDBClient;
import com.influxdb.client.InfluxDBClientFactory;
import com.influxdb.client.QueryApi;
import com.influxdb.client.WriteApiBlocking;
import com.influxdb.client.domain.WritePrecision;
import com.influxdb.client.write.Point;

import nl.tue.set.smolstream.irrigation.data.InfluxConfig;
import nl.tue.set.smolstream.irrigation.data.TsDouble;

public class InfluxHandler {

    private String url;
    private char[] token;
    private String org;
    private String bucket;

    private InfluxDBClient client;
    private QueryApi queryApi;
    private WriteApiBlocking writeApi;
    private DeleteApi deleteApi;

    private boolean delete = true;
    private Instant start;
    private Instant end;

    private static final String WEATHER = "weather";
    private static final String PRECIPITATION = "precipitation";
    private static final String CITY = "city";
    private static final String SENSOR = "sensor";
    private static final String SOIL_MOISTURE = "soil_moisture";
    private static final String FIELD = "field";

    public InfluxHandler(boolean delete, long startTs, long endTs) {
        this.delete = delete;
        this.start = Instant.ofEpochSecond(startTs);
        this.end = Instant.ofEpochSecond(endTs);

        // Initialize InfluxDB client
        Properties influxConfig = InfluxConfig.loadSecrets();
        url = influxConfig.getProperty("url");
        token = influxConfig.getProperty("token").toCharArray();
        org = influxConfig.getProperty("org");
        bucket = influxConfig.getProperty("bucket");

        client = InfluxDBClientFactory.create(url, token, org, bucket);
        queryApi = client.getQueryApi();
        writeApi = client.getWriteApiBlocking();
        deleteApi = client.getDeleteApi();
    }

    public void writePrecipitation(String city, TsDouble v) {
        writeApi.writePoint(bucket, org,
            Point.measurement(WEATHER)
                .addTag(CITY, city)
                .addField(PRECIPITATION, v.value)
                .time(Instant.ofEpochSecond(v.ts), WritePrecision.S));
    }

    public void writeSoilMoisture(String field, TsDouble v) {
        writeApi.writePoint(bucket, org,
            Point.measurement(SENSOR)
                .addTag(FIELD, field)
                .addField(SOIL_MOISTURE, v.value)
                .time(Instant.ofEpochSecond(v.ts), WritePrecision.S));
    }

    public void close() {
        OffsetDateTime start_ = OffsetDateTime.ofInstant(start, ZoneId.of("GMT"));
        OffsetDateTime stop_  = OffsetDateTime.ofInstant(end, ZoneId.of("GMT"));

        if (delete) {
            deleteApi.delete(start_, stop_, "_measurement=\"" + WEATHER + "\"", bucket, org);
            deleteApi.delete(start_, stop_, "_measurement=\"" + SENSOR + "\"", bucket, org);
        }

        if (client != null) {
            client.close();
        }
    }

    // public void smokeWriteAndList() {
    //     writeApi.writePoint(bucket, org, Point.measurement("ping")
    //         .addField("v", 1)
    //         .time(Instant.now().getEpochSecond(), WritePrecision.S));

    //     String flux = "import \"influxdata/influxdb/v1\"\n" +
    //                 "v1.measurements(bucket: \"" + bucket + "\")";
    //     System.out.println(queryApi.queryRaw(flux));
    // }
}


   
package nl.tue.set.smolstream.irrigation.data;

public class Config {
    public static final String PREFIX_KEY = "si";
    public static final String PREFIX = "http://github.com/emrekenar/SmartIrrigation/ontology#";
    public static final String DOMAIN_FILE = "src/main/resources/SI.owl";
    public static final String PROGRAM_FILE = "src/main/resources/Experiment.smol";

    public long startsAtS;
    public long endsAtS;
    public long weatherTickS;
    public long sensorTickS;
    public long tickS;

    public Config(
        long startsAtS, long endsAtS, long weatherTickS, long sensorTickS, long tickS
    ) {
        this.startsAtS = startsAtS;
        this.endsAtS = endsAtS;
        this.weatherTickS = weatherTickS;
        this.sensorTickS = sensorTickS;
        this.tickS = tickS;
    }
}

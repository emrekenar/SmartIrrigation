package nl.tue.set.smolstream.irrigation.data;

// timestamped double: for sensor data, weather data etc.
public class TsDouble {
    public long ts;
    public double value;

    public TsDouble(long ts, double value) {
        this.ts = ts;
        this.value = value;
    }

    public String toString() {
        return String.valueOf(value);
    }
}

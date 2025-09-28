package nl.tue.set.smolstream.irrigation.data;

public class Field {
    public String name;
    public City locatedIn;
    public double moistLow;
    public double moistHigh;
    public double rain3hMax;

    public Field(String name, City locatedIn, double moistLow, double moistHigh, double rain3hMax) {
        this.name = name;
        this.locatedIn = locatedIn;
        this.moistLow = moistLow;
        this.moistHigh = moistHigh;
        this.rain3hMax = rain3hMax;
    }
}

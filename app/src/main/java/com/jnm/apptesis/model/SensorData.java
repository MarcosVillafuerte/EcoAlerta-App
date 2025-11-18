package com.jnm.apptesis.model;
import java.io.Serializable;
public class SensorData implements Serializable {

    private static final long serialVersionUID = 1L;
    private String timestamp;
    private float co2;
    private float pm25;
    private float pm10;
    private float temperature;
    private float humidity;

    public SensorData(String timestamp, float co2, float pm25, float pm10,
                      float temperature, float humidity) {
        this.timestamp = timestamp;
        this.co2 = co2;
        this.pm25 = pm25;
        this.pm10 = pm10;
        this.temperature = temperature;
        this.humidity = humidity;
    }

    // Getters
    public String getTimestamp() { return timestamp; }
    public float getCo2() { return co2; }
    public float getPm25() { return pm25; }
    public float getPm10() { return pm10; }
    public float getTemperature() { return temperature; }
    public float getHumidity() { return humidity; }
}
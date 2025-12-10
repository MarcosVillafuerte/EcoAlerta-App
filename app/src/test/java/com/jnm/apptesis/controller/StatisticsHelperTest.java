package com.jnm.apptesis.controller;

import org.junit.Test;
import static org.junit.Assert.*;
import com.jnm.apptesis.model.SensorData;
import java.util.ArrayList;
import java.util.List;

public class StatisticsHelperTest {

    @Test
    public void calculateAverage_Temperature_isCorrect() {
        List<SensorData> fakeList = new ArrayList<>();
        // Constructor: (timestamp, co2, pm25, pm10, temp, hum)
        fakeList.add(new SensorData("ts", 0, 0, 0, 20f, 0));
        fakeList.add(new SensorData("ts", 0, 0, 0, 30f, 0));
        fakeList.add(new SensorData("ts", 0, 0, 0, 40f, 0));

        float result = StatisticsHelper.calculateAverage(fakeList, StatisticsHelper.SensorType.TEMPERATURE);
        assertEquals(30f, result, 0.01f);
    }

    @Test
    public void calculateAverage_CO2_isCorrect() {

        List<SensorData> fakeList = new ArrayList<>();
        fakeList.add(new SensorData("ts", 400f, 0, 0, 0, 0));
        fakeList.add(new SensorData("ts", 500f, 0, 0, 0, 0));

        float result = StatisticsHelper.calculateAverage(fakeList, StatisticsHelper.SensorType.CO2);
        assertEquals(450f, result, 0.01f);
    }

    @Test
    public void findMax_PM25_ignoresInvalidData() {
        List<SensorData> fakeList = new ArrayList<>();
        fakeList.add(new SensorData("ts", 0, 10f, 0, 0, 0));
        fakeList.add(new SensorData("ts", 0, 50f, 0, 0, 0)); // Este es el máximo real
        fakeList.add(new SensorData("ts", 0, Float.NaN, 0, 0, 0)); // Error de sensor

        float result = StatisticsHelper.findMax(fakeList, StatisticsHelper.SensorType.PM25);

        assertEquals(50f, result, 0.01f);
    }
}
package com.jnm.apptesis.controller;

import com.jnm.apptesis.model.SensorData;
import java.util.List;

public class StatisticsHelper {

    public enum SensorType {
        CO2, PM25, PM10, TEMPERATURE, HUMIDITY
    }

    public static float calculateAverage(List<SensorData> dataList, SensorType type) {
        if (dataList == null || dataList.isEmpty()) return 0f;

        float sum = 0;
        int count = 0;

        for (SensorData data : dataList) {
            float value = getValueByType(data, type);

            if (!Float.isNaN(value) && !Float.isInfinite(value)) {
                sum += value;
                count++;
            }
        }
        return count > 0 ? sum / count : 0f;
    }

    public static float findMax(List<SensorData> dataList, SensorType type) {
        if (dataList == null || dataList.isEmpty()) return 0f;

        float max = Float.NEGATIVE_INFINITY;
        boolean found = false;

        for (SensorData data : dataList) {
            float value = getValueByType(data, type);

            if (!Float.isNaN(value) && !Float.isInfinite(value)) {
                max = Math.max(max, value);
                found = true;
            }
        }
        return found ? max : 0f;
    }

    public static float findMin(List<SensorData> dataList, SensorType type) {
        if (dataList == null || dataList.isEmpty()) return 0f;

        float min = Float.POSITIVE_INFINITY;
        boolean found = false;

        for (SensorData data : dataList) {
            float value = getValueByType(data, type);

            if (!Float.isNaN(value) && !Float.isInfinite(value)) {
                min = Math.min(min, value);
                found = true;
            }
        }
        return found ? min : 0f;
    }

    private static float getValueByType(SensorData data, SensorType type) {
        switch (type) {
            case CO2: return data.getCo2();
            case PM25: return data.getPm25();
            case PM10: return data.getPm10();
            case TEMPERATURE: return data.getTemperature();
            case HUMIDITY: return data.getHumidity();
            default: return 0f;
        }
    }
}
package com.jnm.apptesis.model;

import java.util.ArrayList;

public class DataRepository {
    private static DataRepository instance;
    private ArrayList<SensorData> sensorDataList;

    private DataRepository() {
        sensorDataList = new ArrayList<>();
    }

    public static synchronized DataRepository getInstance() {
        if (instance == null) {
            instance = new DataRepository();
        }
        return instance;
    }

    public void setSensorData(ArrayList<SensorData> data) {
        this.sensorDataList = data;
    }

    public ArrayList<SensorData> getSensorData() {
        return sensorDataList;
    }

    // Limpiar si es necesario
    public void clear() {
        if (sensorDataList != null) sensorDataList.clear();
    }
}
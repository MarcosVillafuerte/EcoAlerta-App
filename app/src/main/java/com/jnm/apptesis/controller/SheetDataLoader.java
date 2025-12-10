package com.jnm.apptesis.controller;

import android.util.Log;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.jnm.apptesis.model.SensorData;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import android.os.Handler;
import android.os.Looper;

public class SheetDataLoader {
    private static final String TAG = "SheetDataLoader";

    private static final String SCRIPT_URL = "https://script.google.com/macros/s/AKfycbz-QY5b8kHwuqw4WVI15jBGojbb-tXScQhm8F67gFMNBlp2Qzc1AqSMu7xrBMOB4S1u/exec";

    private final Executor executor = Executors.newSingleThreadExecutor();
    private final Handler handler = new Handler(Looper.getMainLooper());

    public interface DataLoadCallback {
        void onSuccess(ArrayList<SensorData> data);
        void onError(String error);
    }

    public void fetchLatestData(DataLoadCallback callback) {
        executor.execute(() -> {
            try {
                URL url = new URL(SCRIPT_URL);
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);

                connection.setInstanceFollowRedirects(true);

                int responseCode = connection.getResponseCode();
                if (responseCode == HttpURLConnection.HTTP_MOVED_TEMP || responseCode == HttpURLConnection.HTTP_MOVED_PERM) {
                    String newUrl = connection.getHeaderField("Location");
                    connection = (HttpURLConnection) new URL(newUrl).openConnection();
                }

                BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                StringBuilder result = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    result.append(line);
                }
                reader.close();

                Gson gson = new Gson();
                Type listType = new TypeToken<ArrayList<SensorData>>(){}.getType();
                ArrayList<SensorData> rawDataList = gson.fromJson(result.toString(), listType);

                ArrayList<SensorData> cleanedDataList = cleanSensorData(rawDataList);

                handler.post(() -> {
                    if (cleanedDataList != null && !cleanedDataList.isEmpty()) {
                        callback.onSuccess(cleanedDataList);
                    } else {
                        callback.onError("La lista de datos está vacía");
                    }
                });

            } catch (Exception e) {
                Log.e(TAG, "Error descargando JSON", e);
                handler.post(() -> callback.onError(e.getMessage()));
            }
        });
    }


    private ArrayList<SensorData> cleanSensorData(ArrayList<SensorData> rawList) {
        if (rawList == null || rawList.isEmpty()) return rawList;

        ArrayList<SensorData> cleanedList = new ArrayList<>();

        float lastValidCO2 = 550f;
        float lastValidPM25 = 5f;
        float lastValidPM10 = 22f;
        float lastValidTemp = 22f;
        float lastValidHum = 75f;

        for (SensorData data : rawList) {
            float co2 = data.getCo2();
            float pm25 = data.getPm25();
            float pm10 = data.getPm10();
            float temp = data.getTemperature();
            float hum = data.getHumidity();

            if (co2 > 4900) {
                Log.w("PRUEBA_INTEGRACION", "¡ALERTA! Pico de error detectado: " + co2 + " ppm. Aplicando filtro de limpieza.");
            }

            if (co2 > 4900 || co2 <= 0) {
                co2 = lastValidCO2;
            } else {
                lastValidCO2 = co2;
            }


            if (pm25 <= 0) pm25 = lastValidPM25; else lastValidPM25 = pm25;
            if (pm10 <= 0) pm10 = lastValidPM10; else lastValidPM10 = pm10;

            if (temp == 0) temp = lastValidTemp; else lastValidTemp = temp;
            if (hum <= 0) hum = lastValidHum; else lastValidHum = hum;

            SensorData cleanedData = new SensorData(
                    data.getTimestamp(),
                    co2,
                    pm25,
                    pm10,
                    temp,
                    hum
            );
            cleanedList.add(cleanedData);
        }

        return cleanedList;
    }
}
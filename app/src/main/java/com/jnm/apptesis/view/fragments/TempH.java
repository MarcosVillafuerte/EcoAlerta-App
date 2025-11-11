package com.jnm.apptesis.view.fragments;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.github.mikephil.charting.utils.Utils;
import com.jnm.apptesis.R;
import com.jnm.apptesis.databinding.FragmentTempHBinding;
import com.jnm.apptesis.model.SensorData;
import com.jnm.apptesis.controller.ExcelReader;
import com.jnm.apptesis.controller.GoogleDriveManager;
import com.jnm.apptesis.controller.RecommendationEngine;
import com.jnm.apptesis.view.RecommendationDetailActivity;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

public class TempH extends Fragment {

    private FragmentTempHBinding binding;
    private List<SensorData> sensorDataList;
    private GoogleDriveManager driveManager;
    private Handler mainHandler;
    private ExcelReader excelReader;
    private int colorPrimary;
    private int colorAccent;
    private String currentTempStatus = "SIN DATOS";
    private String currentHumidityStatus = "SIN DATOS";
    private String currentTempValue = "-- °C";
    private String currentHumidityValue = "-- %";

    // Formato de fecha corregido
    private static final DateTimeFormatter TIMESTAMP_FORMATTER = DateTimeFormatter.ofPattern("d/M/yyyy H:mm:ss");
    private static final String TAG = "TempHFragment";

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mainHandler = new Handler(Looper.getMainLooper());
        if (getContext() != null) {
            driveManager = new GoogleDriveManager(requireContext());
            excelReader = new ExcelReader(requireContext());
            colorPrimary = ContextCompat.getColor(requireContext(), R.color.colorPrimary);
            colorAccent = ContextCompat.getColor(requireContext(), R.color.colorAccent);
            Utils.init(getContext());
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentTempHBinding.inflate(inflater, container, false);
        binding.cardRecommendationTemp.setOnClickListener(v -> {
            Intent intent = new Intent(getActivity(), RecommendationDetailActivity.class);
            intent.putExtra("RECOMMENDATION_TYPE", "TEMP");
            intent.putExtra("CURRENT_STATUS", currentTempStatus);
            intent.putExtra("CURRENT_VALUE", currentTempValue);
            startActivity(intent);
        });
        binding.cardRecommendationHumidity.setOnClickListener(v -> {
            Intent intent = new Intent(getActivity(), RecommendationDetailActivity.class);
            intent.putExtra("RECOMMENDATION_TYPE", "HUMIDITY");
            intent.putExtra("CURRENT_STATUS", currentHumidityStatus);
            intent.putExtra("CURRENT_VALUE", currentHumidityValue);
            startActivity(intent);
        });
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (getArguments() != null && getArguments().containsKey("fullSensorDataList")) {
            sensorDataList = (ArrayList<SensorData>) getArguments().getSerializable("fullSensorDataList");
            Log.d(TAG, "Datos recibidos de MainActivity: " + (sensorDataList != null ? sensorDataList.size() : 0) + " registros");
        } else {
            Log.e(TAG, "No se recibieron datos de MainActivity.");
            sensorDataList = new ArrayList<>();
        }
        setupSwipeRefresh();
        setupLineChartHistorical();
        setupBarChart();
        if (sensorDataList == null || sensorDataList.isEmpty()) {
            clearUI();
        } else {
            updateUI();
            updateLineChartHistorical();
            updateBarChart();
        }
    }

    private void setupSwipeRefresh() {
        binding.swipeRefreshLayoutTempH.setOnRefreshListener(this::autoLoadData);
        binding.swipeRefreshLayoutTempH.setColorSchemeColors(colorPrimary, colorAccent);
    }

    private void autoLoadData() {
        if (driveManager == null || excelReader == null) {
            if (binding != null) binding.swipeRefreshLayoutTempH.setRefreshing(false);
            return;
        }
        if (!binding.swipeRefreshLayoutTempH.isRefreshing()){
            showToast("Descargando datos...");
        }
        binding.swipeRefreshLayoutTempH.setRefreshing(true);
        driveManager.downloadLatestExcel(new GoogleDriveManager.DownloadCallback() {
            @Override
            public void onSuccess(byte[] fileData) {
                InputStream inputStream = new ByteArrayInputStream(fileData);
                excelReader.readExcelData(inputStream, new ExcelReader.ExcelReadCallback() {
                    @Override
                    public void onSuccess(List<SensorData> data) {
                        if (binding == null || getContext() == null) return;
                        if (data == null || data.isEmpty()) {
                            showToast("No se encontraron datos válidos.");
                            clearUI();
                        } else {
                            Log.d(TAG, "Datos cargados: " + data.size() + " registros.");
                            sensorDataList = data;
                            updateUI();
                            updateLineChartHistorical();
                            updateBarChart();
                            showToast("Datos cargados");
                        }
                        binding.swipeRefreshLayoutTempH.setRefreshing(false);
                    }
                    @Override
                    public void onError(String error) {
                        if (binding == null || getContext() == null) return;
                        Log.e(TAG, "Error de ExcelReader: " + error);
                        showToast("Error al leer el archivo: " + error);
                        clearUI();
                        binding.swipeRefreshLayoutTempH.setRefreshing(false);
                    }
                });
            }
            @Override
            public void onError(String error) {
                mainHandler.post(() -> {
                    if (binding == null || getContext() == null) return;
                    Log.e(TAG, "Error al descargar: " + error);
                    showToast("Error al descargar datos: " + error);
                    clearUI();
                    binding.swipeRefreshLayoutTempH.setRefreshing(false);
                });
            }
        });
    }

    // --- ¡¡MÉTODO DE FILTRADO CORREGIDO!! ---
    /**
     * Filtra la lista completa y devuelve solo los datos DEL DÍA MÁS RECIENTE en el Excel.
     */
    private List<SensorData> filterDataForMostRecentDay(List<SensorData> allData) {
        ArrayList<SensorData> dailyData = new ArrayList<>();
        if (allData == null || allData.isEmpty()) {
            return dailyData;
        }

        // 1. Encontrar la fecha del *último* registro en el Excel
        LocalDate mostRecentDate = null;
        try {
            String lastTimestampStr = allData.get(allData.size() - 1).getTimestamp();
            mostRecentDate = LocalDateTime.parse(lastTimestampStr, TIMESTAMP_FORMATTER).toLocalDate();
            Log.d(TAG, "La fecha más reciente en el Excel es: " + mostRecentDate.toString());
        } catch (Exception e) {
            Log.e(TAG, "No se pudo determinar la fecha más reciente.", e);
            // Fallback: solo devolver el último ítem
            dailyData.add(allData.get(allData.size() - 1));
            return dailyData;
        }

        // 2. Filtrar todos los datos que coincidan con esa fecha más reciente
        int parseErrors = 0;
        for (SensorData data : allData) {
            try {
                LocalDateTime timestamp = LocalDateTime.parse(data.getTimestamp(), TIMESTAMP_FORMATTER);

                // 3. Comparar si la fecha del registro es IGUAL a la fecha más reciente
                if (timestamp.toLocalDate().isEqual(mostRecentDate)) {
                    dailyData.add(data);
                }
            } catch (Exception e) {
                parseErrors++;
                if (parseErrors < 5) Log.w(TAG, "Error parseando timestamp en filtro: " + data.getTimestamp());
            }
        }

        // 3. (Respaldo) Si por alguna razón sigue vacío, solo devolver la última fila.
        if (dailyData.isEmpty() && !allData.isEmpty()) {
            Log.w(TAG, "Filtro falló, usando el último registro como respaldo.");
            dailyData.add(allData.get(allData.size() - 1));
        }

        Log.d(TAG, "Filtradas " + dailyData.size() + " filas para el día " + mostRecentDate);
        return dailyData;
    }
    // --- FIN DEL MÉTODO DE FILTRADO CORREGIDO ---


    private void clearUI() {
        if (binding == null) return;
        binding.tvTempCurrent.setText("-- °C");
        binding.tvHumidityCurrent.setText("-- %");
        binding.tvTempHStatus.setText("Sin datos");
        binding.tvTempAvg.setText("-- °C"); binding.tvTempMax.setText("-- °C"); binding.tvTempMin.setText("-- °C");
        binding.tvHumidityAvg.setText("-- %"); binding.tvHumidityMax.setText("-- %"); binding.tvHumidityMin.setText("-- %");
        binding.tvTempRecommendation.setText("No hay datos disponibles.");
        binding.tvHumidityRecommendation.setText("No hay datos disponibles.");
        currentTempStatus = "SIN DATOS";
        currentHumidityStatus = "SIN DATOS";
        currentTempValue = "-- °C";
        currentHumidityValue = "-- %";
        binding.chartTempHLine.clear();
        binding.chartTempHLine.setNoDataText("Esperando datos...");
        binding.chartTempHLine.invalidate();
        binding.chartTempHBar.clear();
        binding.chartTempHBar.setNoDataText("Esperando datos...");
        binding.chartTempHBar.invalidate();
    }

    private void showToast(String message) {
        if (isAdded() && getContext() != null) {
            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
        }
    }

    private void updateUI() {

        List<SensorData> dailyData = filterDataForMostRecentDay(sensorDataList);
        Log.d(TAG, "Actualizando UI con " + dailyData.size() + " registros del día más reciente.");

        if (dailyData.isEmpty() || getContext() == null || binding == null) {
            clearUI();
            return;
        }

        SensorData lastData = dailyData.get(dailyData.size() - 1);
        float currentTemp = lastData.getTemperature();
        float currentHumidity = lastData.getHumidity();

        if (isValidFloat(currentTemp)) {
            currentTempValue = String.format("%.1f °C", currentTemp);
            binding.tvTempCurrent.setText(currentTempValue);

            if (currentTemp > 25) {
                currentTempStatus = "MALO";
                binding.tvTempHStatus.setText("Temperatura alta");
            } else if (currentTemp < 18) {
                currentTempStatus = "MALO";
                binding.tvTempHStatus.setText("Temperatura baja");
            } else {
                currentTempStatus = "BUENO";
                binding.tvTempHStatus.setText("Condiciones confortables");
            }
            String tempRecommendation = RecommendationEngine.getTempRecommendation(currentTemp);
            binding.tvTempRecommendation.setText(tempRecommendation);

        } else {
            currentTempValue = "-- °C";
            currentTempStatus = "SIN DATOS";
            binding.tvTempCurrent.setText(currentTempValue);
            binding.tvTempRecommendation.setText("Datos insuficientes.");
            binding.tvTempHStatus.setText("Sin datos");
        }

        if (isValidFloat(currentHumidity)) {
            currentHumidityValue = String.format("%.1f %%", currentHumidity);
            binding.tvHumidityCurrent.setText(currentHumidityValue);

            if (currentHumidity > 70) {
                currentHumidityStatus = "MALO";
            } else if (currentHumidity < 30) {
                currentHumidityStatus = "MALO";
            } else {
                currentHumidityStatus = "BUENO";
            }

            String humidityRecommendation = RecommendationEngine.getHumidityRecommendation(currentHumidity);
            binding.tvHumidityRecommendation.setText(humidityRecommendation);

        } else {
            currentHumidityValue = "-- %";
            currentHumidityStatus = "SIN DATOS";
            binding.tvHumidityCurrent.setText(currentHumidityValue);
            binding.tvHumidityRecommendation.setText("Datos insuficientes.");
        }

        float tempSum = 0, tempMax = Float.NEGATIVE_INFINITY, tempMin = Float.POSITIVE_INFINITY;
        float humiditySum = 0, humidityMax = Float.NEGATIVE_INFINITY, humidityMin = Float.POSITIVE_INFINITY;
        int tempCount = 0;
        int humidityCount = 0;

        for (SensorData data : dailyData) { // Usar la lista DIARIA
            float temp = data.getTemperature(); if (isValidFloat(temp)) { tempSum += temp; tempMax = Math.max(tempMax, temp); tempMin = Math.min(tempMin, temp); tempCount++; }
            float humidity = data.getHumidity(); if (isValidFloat(humidity)) { humiditySum += humidity; humidityMax = Math.max(humidityMax, humidity); humidityMin = Math.min(humidityMin, humidity); humidityCount++; }
        }

        if (tempCount > 0) { float tempAvg = tempSum / tempCount; binding.tvTempAvg.setText(String.format("%.1f °C", tempAvg)); binding.tvTempMax.setText(String.format("%.1f °C", tempMax)); binding.tvTempMin.setText(String.format("%.1f °C", tempMin)); } else { binding.tvTempAvg.setText("-- °C"); binding.tvTempMax.setText("-- °C"); binding.tvTempMin.setText("-- °C"); }
        if (humidityCount > 0) { float humidityAvg = humiditySum / humidityCount; binding.tvHumidityAvg.setText(String.format("%.1f %%", humidityAvg)); binding.tvHumidityMax.setText(String.format("%.1f %%", humidityMax)); binding.tvHumidityMin.setText(String.format("%.1f %%", humidityMin)); } else { binding.tvHumidityAvg.setText("-- %"); binding.tvHumidityMax.setText("-- %"); binding.tvHumidityMin.setText("-- %"); }
    }

    private boolean isValidFloat(float value) {
        return !Float.isNaN(value) && !Float.isInfinite(value);
    }

    private void setupLineChartHistorical() {
        LineChart chart = binding.chartTempHLine;
        chart.getDescription().setEnabled(false);
        chart.setDrawGridBackground(false);
        chart.setTouchEnabled(true);
        chart.setDragEnabled(true);
        chart.setScaleEnabled(true);
        chart.setPinchZoom(true);
        chart.setNoDataText("Cargando datos históricos...");
        XAxis xAxis = chart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
        xAxis.setDrawLabels(false);
    }

    private void setupBarChart() {
        BarChart chart = binding.chartTempHBar;
        chart.getDescription().setEnabled(false);
        chart.setDrawGridBackground(false);
        chart.setFitBars(true);
        chart.setNoDataText("Calculando promedios...");
        chart.setTouchEnabled(true);
        chart.setDragEnabled(true);
        chart.setScaleEnabled(true);
        XAxis xAxis = chart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
        xAxis.setDrawLabels(true);
        chart.getAxisLeft().setAxisMinimum(0f);
        chart.getAxisRight().setEnabled(false);
    }

    private void updateLineChartHistorical() {
        if (sensorDataList == null || sensorDataList.isEmpty() || binding == null || getContext() == null) {
            if (binding != null) {
                binding.chartTempHLine.clear();
                binding.chartTempHLine.setNoDataText("No hay datos históricos.");
                binding.chartTempHLine.invalidate();
            }
            return;
        }
        ArrayList<Entry> tempEntries = new ArrayList<>();
        ArrayList<Entry> humidityEntries = new ArrayList<>();
        for (int i = 0; i < sensorDataList.size(); i++) {
            SensorData data = sensorDataList.get(i);
            if (isValidFloat(data.getTemperature())) tempEntries.add(new Entry(i, data.getTemperature()));
            if (isValidFloat(data.getHumidity())) humidityEntries.add(new Entry(i, data.getHumidity()));
        }
        LineDataSet tempDataSet = new LineDataSet(tempEntries, "Temperatura (°C) - Histórico");
        tempDataSet.setColor(Color.RED);
        tempDataSet.setLineWidth(2f);
        tempDataSet.setCircleColor(Color.RED);
        tempDataSet.setCircleRadius(2f);
        tempDataSet.setDrawCircleHole(false);
        tempDataSet.setDrawValues(true);
        tempDataSet.setValueTextColor(Color.BLACK);
        tempDataSet.setValueTextSize(9f);
        tempDataSet.setValueFormatter(new ValueFormatter() {
            @Override
            public String getPointLabel(Entry entry) {
                return String.format(Locale.US, "%.1f", entry.getY());
            }
        });
        tempDataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);
        tempDataSet.setDrawFilled(true);
        if (getContext() != null && Utils.getSDKInt() >= 18) {
            Drawable tempFillDrawable = ContextCompat.getDrawable(getContext(), R.drawable.fade_red);
            tempDataSet.setFillDrawable(tempFillDrawable);
        } else {
            tempDataSet.setFillColor(Color.RED); tempDataSet.setFillAlpha(50);
        }
        LineDataSet humidityDataSet = new LineDataSet(humidityEntries, "Humedad (%) - Histórico");
        humidityDataSet.setColor(Color.BLUE);
        humidityDataSet.setLineWidth(2f);
        humidityDataSet.setCircleColor(Color.BLUE);
        humidityDataSet.setCircleRadius(2f);
        humidityDataSet.setDrawCircleHole(false);
        humidityDataSet.setDrawValues(true);
        humidityDataSet.setValueTextColor(Color.BLACK);
        humidityDataSet.setValueTextSize(9f);
        humidityDataSet.setValueFormatter(new ValueFormatter() {
            @Override
            public String getPointLabel(Entry entry) {
                return String.format(Locale.US, "%.1f", entry.getY());
            }
        });
        humidityDataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);
        humidityDataSet.setDrawFilled(true);
        if (getContext() != null && Utils.getSDKInt() >= 18) {
            Drawable humidityFillDrawable = ContextCompat.getDrawable(getContext(), R.drawable.fade_blue);
            humidityDataSet.setFillDrawable(humidityFillDrawable);
        } else {
            humidityDataSet.setFillColor(Color.BLUE); humidityDataSet.setFillAlpha(50);
        }
        LineData lineData = new LineData();
        if (!tempEntries.isEmpty()) lineData.addDataSet(tempDataSet);
        if (!humidityEntries.isEmpty()) lineData.addDataSet(humidityDataSet);
        binding.chartTempHLine.setData(lineData);
        binding.chartTempHLine.animateX(500);
        binding.chartTempHLine.invalidate();
    }

    private void updateBarChart() {
        // --- LÓGICA MODIFICADA ---
        List<SensorData> dailyData = filterDataForMostRecentDay(sensorDataList);

        if (dailyData.isEmpty() || binding == null || getContext() == null) {
            if(binding != null) {
                binding.chartTempHBar.clear();
                binding.chartTempHBar.setNoDataText("No hay datos para promedios.");
                binding.chartTempHBar.invalidate();
            }
            return;
        }
        Map<Integer, List<Float>> tempsByHour = new HashMap<>();
        int parseErrors = 0;
        Log.d(TAG, "Calculando promedios por hora para BarChart...");
        for (SensorData data : dailyData) { // Usa la lista DIARIA
            try {
                String timestampString = data.getTimestamp();
                if (timestampString != null && !timestampString.isEmpty()) {
                    LocalDateTime timestamp = LocalDateTime.parse(timestampString, TIMESTAMP_FORMATTER);
                    int hour = timestamp.getHour();
                    if (isValidFloat(data.getTemperature())) {
                        tempsByHour.computeIfAbsent(hour, k -> new ArrayList<>()).add(data.getTemperature());
                    }
                }
            } catch (DateTimeParseException e) {
                parseErrors++;
                if (parseErrors < 5) Log.e(TAG, "Error parseando timestamp '" + data.getTimestamp() + "'.");
            } catch (Exception e) {
                Log.e(TAG, "Error procesando timestamp: " + e.getMessage());
            }
        }
        if (parseErrors > 0) showToast("Advertencia: Algunas fechas/horas no se leyeron.");

        ArrayList<BarEntry> barEntries = new ArrayList<>();
        ArrayList<String> xAxisLabels = new ArrayList<>();
        List<Integer> sortedHours = tempsByHour.keySet().stream().sorted().collect(Collectors.toList());
        Log.d(TAG, "Horas encontradas: " + sortedHours.toString());

        for (int i = 0; i < sortedHours.size(); i++) {
            int hour = sortedHours.get(i);
            List<Float> temps = tempsByHour.get(hour);
            float avgTemp = Float.NaN;
            int count = 0;
            if (temps != null && !temps.isEmpty()) {
                float sum = 0;
                for(float temp : temps) {
                    if (isValidFloat(temp)) { sum += temp; count++; }
                }
                if (count > 0) avgTemp = sum / count;
            }
            if (isValidFloat(avgTemp)) {
                barEntries.add(new BarEntry(i, avgTemp));
                xAxisLabels.add(String.format("%02d:00", hour));
            } else {
                Log.w(TAG, "Sin datos válidos para hora " + hour);
            }
        }
        XAxis xAxis = binding.chartTempHBar.getXAxis();
        if (!xAxisLabels.isEmpty()) {
            xAxis.setValueFormatter(new IndexAxisValueFormatter(xAxisLabels));
            xAxis.setLabelCount(Math.min(xAxisLabels.size(), 12));
            xAxis.setGranularity(1f);
            xAxis.setGranularityEnabled(true);
            if (xAxisLabels.size() > 8) {
                xAxis.setLabelRotationAngle(-45);
            } else {
                xAxis.setLabelRotationAngle(0);
            }
            xAxis.setAxisMinimum(-0.5f);
            xAxis.setAxisMaximum(barEntries.size() - 0.5f);
        } else {
            xAxis.setValueFormatter(null);
            xAxis.setLabelCount(0);
            xAxis.setAxisMinimum(0f);
            xAxis.setAxisMaximum(0f);
        }
        if (barEntries.isEmpty()) {
            if(binding != null) {
                binding.chartTempHBar.clear();
                binding.chartTempHBar.setNoDataText("No hay datos de promedios por periodo.");
                binding.chartTempHBar.invalidate();
            }
            return;
        }
        BarDataSet barDataSet = new BarDataSet(barEntries, "Temperatura promedio (°C) - Últ. Día");
        barDataSet.setColor(colorPrimary);
        barDataSet.setValueTextColor(Color.BLACK);
        barDataSet.setValueTextSize(10f);
        barDataSet.setDrawValues(true);
        barDataSet.setValueFormatter(new ValueFormatter() {
            @Override
            public String getBarLabel(BarEntry barEntry) {
                return isValidFloat(barEntry.getY()) ? String.format(Locale.US, "%.1f", barEntry.getY()) : "";
            }
        });
        BarData barData = new BarData(barDataSet);
        barData.setBarWidth(0.7f);
        binding.chartTempHBar.setData(barData);
        Log.d(TAG, "Actualizando BarChart con " + barEntries.size() + " barras.");
        binding.chartTempHBar.animateY(1000);
        binding.chartTempHBar.invalidate();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
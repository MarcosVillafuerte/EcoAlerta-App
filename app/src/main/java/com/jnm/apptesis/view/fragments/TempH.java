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
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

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

    private int colorPrimary;
    private int colorAccent;

    private String currentTempStatus = "SIN DATOS";
    private String currentHumidityStatus = "SIN DATOS";
    private String currentTempValue = "-- °C";
    private String currentHumidityValue = "-- %";


    private static final DateTimeFormatter TIMESTAMP_FORMATTER = DateTimeFormatter.ofPattern("MM/dd/yyyy HH:mm");
    private static final String TAG = "TempHFragment";

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mainHandler = new Handler(Looper.getMainLooper());
        driveManager = new GoogleDriveManager(requireContext());

        colorPrimary = ContextCompat.getColor(requireContext(), R.color.colorPrimary);
        colorAccent = ContextCompat.getColor(requireContext(), R.color.colorAccent);

        if(getContext() != null) Utils.init(getContext());
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentTempHBinding.inflate(inflater, container, false);

        binding.cardRecommendationTemp.setOnClickListener(v -> {
            Intent intent = new Intent(getActivity(), RecommendationDetailActivity.class);
            intent.putExtra("RECOMMENDATION_TYPE", "TEMP");
            intent.putExtra("CURRENT_STATUS", currentTempStatus); // <-- AÑADIDO
            intent.putExtra("CURRENT_VALUE", currentTempValue);   // <-- AÑADIDO
            startActivity(intent);
        });

        binding.cardRecommendationHumidity.setOnClickListener(v -> {
            Intent intent = new Intent(getActivity(), RecommendationDetailActivity.class);
            intent.putExtra("RECOMMENDATION_TYPE", "HUMIDITY");
            intent.putExtra("CURRENT_STATUS", currentHumidityStatus); // <-- AÑADIDO
            intent.putExtra("CURRENT_VALUE", currentHumidityValue);   // <-- AÑADIDO
            startActivity(intent);
        });


        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        setupSwipeRefresh();
        setupLineChartHistorical();
        setupBarChart();

        autoLoadData();
    }

    private void setupSwipeRefresh() {
        binding.swipeRefreshLayoutTempH.setOnRefreshListener(this::autoLoadData);
        binding.swipeRefreshLayoutTempH.setColorSchemeColors(Color.RED, Color.BLUE);
    }

    private void autoLoadData() {
        if (!binding.swipeRefreshLayoutTempH.isRefreshing()){
            showToast("Descargando datos...");
        }
        binding.swipeRefreshLayoutTempH.setRefreshing(true);

        driveManager.downloadLatestExcel(new GoogleDriveManager.DownloadCallback() {
            @Override
            public void onSuccess(byte[] fileData) {
                mainHandler.post(() -> {
                    sensorDataList = ExcelReader.readExcelFromBytes(fileData);

                    if (sensorDataList == null || sensorDataList.isEmpty()) {
                        showToast("No se encontraron datos válidos.");
                        clearUI();
                    } else {
                        Log.d(TAG, "Datos cargados: " + sensorDataList.size() + " registros.");
                        updateUI();
                        updateLineChartHistorical();
                        updateBarChart();
                        showToast("Datos cargados");
                    }
                    binding.swipeRefreshLayoutTempH.setRefreshing(false);
                });
            }

            @Override
            public void onError(String error) {
                mainHandler.post(() -> {
                    Log.e(TAG, "Error al descargar: " + error);
                    showToast("Error al descargar datos");
                    binding.swipeRefreshLayoutTempH.setRefreshing(false);
                    clearUI();
                });
            }
        });
    }

    private void clearUI() {
        binding.tvTempCurrent.setText("-- °C");
        binding.tvHumidityCurrent.setText("-- %");
        binding.tvTempHStatus.setText("Sin datos");
        binding.tvTempAvg.setText("-- °C"); binding.tvTempMax.setText("-- °C"); binding.tvTempMin.setText("-- °C");
        binding.tvHumidityAvg.setText("-- %"); binding.tvHumidityMax.setText("-- %"); binding.tvHumidityMin.setText("-- %");

        binding.tvTempRecommendation.setText("No hay datos disponibles.");
        binding.tvHumidityRecommendation.setText("No hay datos disponibles.");

        // Limpiar variables de estado
        currentTempStatus = "SIN DATOS";
        currentHumidityStatus = "SIN DATOS";
        currentTempValue = "-- °C";
        currentHumidityValue = "-- %";

        if (binding != null) {
            binding.chartTempHLine.clear();
            binding.chartTempHLine.setNoDataText("Esperando datos...");
            binding.chartTempHLine.invalidate();
            binding.chartTempHBar.clear();
            binding.chartTempHBar.setNoDataText("Esperando datos...");
            binding.chartTempHBar.invalidate();
        }
    }


    private void showToast(String message) {
        if (isAdded() && getContext() != null) {
            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
        }
    }

    private void updateUI() {
        if (sensorDataList == null || sensorDataList.isEmpty()) { clearUI(); return; }
        SensorData lastData = sensorDataList.get(sensorDataList.size() - 1);
        float currentTemp = lastData.getTemperature();
        float currentHumidity = lastData.getHumidity();


        // --- 1. Actualizar Temperatura ---
        if (isValidFloat(currentTemp)) {
            currentTempValue = String.format("%.1f °C", currentTemp);
            binding.tvTempCurrent.setText(currentTempValue);

            // Determinar estado de Temperatura
            if (currentTemp > 25) {
                currentTempStatus = "MALO"; // "MALO" para calor
                binding.tvTempHStatus.setText("Temperatura alta");
            } else if (currentTemp < 18) {
                currentTempStatus = "MALO"; // "MALO" para frío
                binding.tvTempHStatus.setText("Temperatura baja");
            } else {
                currentTempStatus = "BUENO";
                binding.tvTempHStatus.setText("Condiciones confortables");
            }

            // Obtener recomendación de Temperatura
            String tempRecommendation = RecommendationEngine.getTempRecommendation(currentTemp);
            binding.tvTempRecommendation.setText(tempRecommendation);

        } else {
            currentTempValue = "-- °C";
            currentTempStatus = "SIN DATOS";
            binding.tvTempCurrent.setText(currentTempValue);
            binding.tvTempRecommendation.setText("Datos insuficientes.");
            binding.tvTempHStatus.setText("Sin datos");
        }

        // --- 2. Actualizar Humedad ---
        if (isValidFloat(currentHumidity)) {
            currentHumidityValue = String.format("%.1f %%", currentHumidity);
            binding.tvHumidityCurrent.setText(currentHumidityValue);

            // TODO: Debes crear esta lógica en tu RecommendationEngine
            // currentHumidityStatus = RecommendationEngine.getHumidityStatus(currentHumidity);
            // String humidityRecommendation = RecommendationEngine.getHumidityRecommendation(currentHumidity);

            // Lógica de ejemplo (temporal):
            if (currentHumidity > 70) {
                currentHumidityStatus = "MALO";
                binding.tvHumidityRecommendation.setText("Humedad alta. Ventilar para evitar moho.");
            } else if (currentHumidity < 30) {
                currentHumidityStatus = "MALO";
                binding.tvHumidityRecommendation.setText("Humedad baja. Puede causar resequedad.");
            } else {
                currentHumidityStatus = "BUENO";
                binding.tvHumidityRecommendation.setText("Humedad en rango confortable.");
            }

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

        for (SensorData data : sensorDataList) {
            float temp = data.getTemperature(); if (isValidFloat(temp)) { tempSum += temp; tempMax = Math.max(tempMax, temp); tempMin = Math.min(tempMin, temp); tempCount++; }
            float humidity = data.getHumidity(); if (isValidFloat(humidity)) { humiditySum += humidity; humidityMax = Math.max(humidityMax, humidity); humidityMin = Math.min(humidityMin, humidity); humidityCount++; }
        }

        if (tempCount > 0) { float tempAvg = tempSum / tempCount; binding.tvTempAvg.setText(String.format("%.1f °C", tempAvg)); binding.tvTempMax.setText(String.format("%.1f °C", tempMax)); binding.tvTempMin.setText(String.format("%.1f °C", tempMin)); } else { binding.tvTempAvg.setText("-- °C"); binding.tvTempMax.setText("-- °C"); binding.tvTempMin.setText("-- °C"); }
        if (humidityCount > 0) { float humidityAvg = humiditySum / humidityCount; binding.tvHumidityAvg.setText(String.format("%.1f %%", humidityAvg)); binding.tvHumidityMax.setText(String.format("%.1f %%", humidityMax)); binding.tvHumidityMin.setText(String.format("%.1f %%", humidityMin)); } else { binding.tvHumidityAvg.setText("-- %"); binding.tvHumidityMax.setText("-- %"); binding.tvHumidityMin.setText("-- %"); }
    }

    private boolean isValidFloat(float value) {
        return !Float.isNaN(value) && !Float.isInfinite(value);
    }


    // --- Configuración de Gráficos (Sin cambios) ---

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


    // --- Actualización de Gráficos (Sin cambios) ---

    private void updateLineChartHistorical() {
        if (sensorDataList == null || sensorDataList.isEmpty()) {
            binding.chartTempHLine.clear();
            binding.chartTempHLine.setNoDataText("No hay datos históricos.");
            binding.chartTempHLine.invalidate();
            return;
        }

        ArrayList<Entry> tempEntries = new ArrayList<>();
        ArrayList<Entry> humidityEntries = new ArrayList<>();

        for (int i = 0; i < sensorDataList.size(); i++) {
            SensorData data = sensorDataList.get(i);
            if (isValidFloat(data.getTemperature())) tempEntries.add(new Entry(i, data.getTemperature()));
            if (isValidFloat(data.getHumidity())) humidityEntries.add(new Entry(i, data.getHumidity()));
        }

        LineDataSet tempDataSet = new LineDataSet(tempEntries, "Temperatura (°C)");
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

        LineDataSet humidityDataSet = new LineDataSet(humidityEntries, "Humedad (%)");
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
        if (sensorDataList == null || sensorDataList.isEmpty()) { binding.chartTempHBar.clear(); binding.chartTempHBar.setNoDataText("No hay datos para promedios."); binding.chartTempHBar.invalidate(); return; }
        Map<Integer, List<Float>> tempsByHour = new HashMap<>(); int parseErrors = 0; Log.d(TAG, "Calculando promedios por hora para BarChart...");
        for (SensorData data : sensorDataList) { try { String timestampString = data.getTimestamp(); if (timestampString != null && !timestampString.isEmpty()) { LocalDateTime timestamp = LocalDateTime.parse(timestampString, TIMESTAMP_FORMATTER); int hour = timestamp.getHour(); if (isValidFloat(data.getTemperature())) { tempsByHour.computeIfAbsent(hour, k -> new ArrayList<>()).add(data.getTemperature()); } } } catch (DateTimeParseException e) { parseErrors++; if (parseErrors < 5) Log.e(TAG, "Error parseando timestamp '" + data.getTimestamp() + "'. ¿Formato correcto ("+TIMESTAMP_FORMATTER.toString()+")?"); else if (parseErrors == 5) Log.e(TAG, "Demasiados errores de parseo."); } catch (Exception e) { Log.e(TAG, "Error procesando timestamp: " + e.getMessage()); } }
        if (parseErrors > 0) showToast("Advertencia: Algunas fechas/horas no se leyeron.");
        ArrayList<BarEntry> barEntries = new ArrayList<>(); ArrayList<String> xAxisLabels = new ArrayList<>(); List<Integer> sortedHours = tempsByHour.keySet().stream().sorted().collect(Collectors.toList()); Log.d(TAG, "Horas encontradas: " + sortedHours.toString());
        for (int i = 0; i < sortedHours.size(); i++) { int hour = sortedHours.get(i); List<Float> temps = tempsByHour.get(hour); float avgTemp = Float.NaN; int count = 0; if (temps != null && !temps.isEmpty()) { float sum = 0; for(float temp : temps) { if (isValidFloat(temp)) { sum += temp; count++; } } if (count > 0) avgTemp = sum / count; } if (isValidFloat(avgTemp)) { barEntries.add(new BarEntry(i, avgTemp)); xAxisLabels.add(String.format("%02d:00", hour)); } else { Log.w(TAG, "Sin datos válidos para hora " + hour); } }
        XAxis xAxis = binding.chartTempHBar.getXAxis(); if (!xAxisLabels.isEmpty()) { xAxis.setValueFormatter(new IndexAxisValueFormatter(xAxisLabels)); xAxis.setLabelCount(Math.min(xAxisLabels.size(), 12)); xAxis.setGranularity(1f); xAxis.setGranularityEnabled(true); if (xAxisLabels.size() > 8) { xAxis.setLabelRotationAngle(-45); } else { xAxis.setLabelRotationAngle(0); } xAxis.setAxisMinimum(-0.5f); xAxis.setAxisMaximum(barEntries.size() - 0.5f); } else { Log.w(TAG, "No se generaron etiquetas para BarChart."); xAxis.setValueFormatter(null); xAxis.setLabelCount(0); xAxis.setAxisMinimum(0f); xAxis.setAxisMaximum(0f); }
        if (barEntries.isEmpty()) { Log.w(TAG, "BarChart sin entradas válidas."); binding.chartTempHBar.clear(); binding.chartTempHBar.setNoDataText("No hay datos de promedios por periodo."); binding.chartTempHBar.invalidate(); return; }
        BarDataSet barDataSet = new BarDataSet(barEntries, "Temperatura promedio (°C)"); barDataSet.setColor(colorPrimary); barDataSet.setValueTextColor(Color.BLACK); barDataSet.setValueTextSize(10f); barDataSet.setDrawValues(true); barDataSet.setValueFormatter(new ValueFormatter() { @Override public String getBarLabel(BarEntry barEntry) { return isValidFloat(barEntry.getY()) ? String.format(Locale.US, "%.1f", barEntry.getY()) : ""; } });
        BarData barData = new BarData(barDataSet); barData.setBarWidth(0.7f);
        binding.chartTempHBar.setData(barData); Log.d(TAG, "Actualizando BarChart con " + barEntries.size() + " barras."); binding.chartTempHBar.animateY(1000); binding.chartTempHBar.invalidate();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
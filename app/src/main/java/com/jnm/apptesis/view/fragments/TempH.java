package com.jnm.apptesis.view.fragments;

import android.graphics.Color;
import android.graphics.drawable.Drawable; // Para el degradado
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
import com.github.mikephil.charting.utils.Utils; // Para el degradado
import com.jnm.apptesis.R;
import com.jnm.apptesis.databinding.FragmentTempHBinding;
import com.jnm.apptesis.model.SensorData;
import com.jnm.apptesis.controller.ExcelReader;
import com.jnm.apptesis.controller.GoogleDriveManager;
import com.jnm.apptesis.controller.RecommendationEngine;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale; // Para formateo de números
import java.util.Map;
import java.util.stream.Collectors;

public class TempH extends Fragment {

    private FragmentTempHBinding binding;
    private List<SensorData> sensorDataList;
    private GoogleDriveManager driveManager;
    private Handler mainHandler;

    private int colorPrimary;
    private int colorAccent;

    // Ajusta este patrón para que coincida EXACTAMENTE con tu Excel ("MM/dd/yyyy HH:mm")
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
                        updateLineChartHistorical(); // Actualizar gráfico de línea
                        updateBarChart();           // Actualizar gráfico de barras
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

    // Limpia UI y los gráficos
    private void clearUI() {
        binding.tvTempCurrent.setText("-- °C");
        binding.tvHumidityCurrent.setText("-- %");
        binding.tvTempHStatus.setText("Sin datos");
        binding.tvTempAvg.setText("-- °C"); binding.tvTempMax.setText("-- °C"); binding.tvTempMin.setText("-- °C");
        binding.tvHumidityAvg.setText("-- %"); binding.tvHumidityMax.setText("-- %"); binding.tvHumidityMin.setText("-- %");
        binding.tvTempHRecommendation.setText("No hay datos disponibles.");
        if (binding != null) {
            binding.chartTempHLine.clear();
            binding.chartTempHLine.setNoDataText("Esperando datos...");
            binding.chartTempHLine.invalidate();
            binding.chartTempHBar.clear(); // Limpiar BarChart
            binding.chartTempHBar.setNoDataText("Esperando datos...");
            binding.chartTempHBar.invalidate();
        }
    }


    private void showToast(String message) {
        if (isAdded() && getContext() != null) {
            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
        }
    }

    // Actualiza los TextViews con los últimos datos y estadísticas
    private void updateUI() {
        if (sensorDataList == null || sensorDataList.isEmpty()) { clearUI(); return; }
        SensorData lastData = sensorDataList.get(sensorDataList.size() - 1); float currentTemp = lastData.getTemperature(); float currentHumidity = lastData.getHumidity();
        binding.tvTempCurrent.setText(isValidFloat(currentTemp) ? String.format("%.1f °C", currentTemp) : "-- °C"); binding.tvHumidityCurrent.setText(isValidFloat(currentHumidity) ? String.format("%.1f %%", currentHumidity) : "-- %");
        String recommendation = isValidFloat(currentTemp) ? RecommendationEngine.getTempRecommendation(currentTemp) : "Datos insuficientes."; binding.tvTempHRecommendation.setText(recommendation);
        if (isValidFloat(currentTemp)) { if (currentTemp > 18 && currentTemp < 25) { binding.tvTempHStatus.setText("Condiciones confortables");} else if (currentTemp < 18) { binding.tvTempHStatus.setText("Temperatura baja"); } else { binding.tvTempHStatus.setText("Temperatura alta"); } } else { binding.tvTempHStatus.setText("Sin datos"); }
        float tempSum = 0, tempMax = Float.NEGATIVE_INFINITY, tempMin = Float.POSITIVE_INFINITY; float humiditySum = 0, humidityMax = Float.NEGATIVE_INFINITY, humidityMin = Float.POSITIVE_INFINITY; int tempCount = 0; int humidityCount = 0;
        for (SensorData data : sensorDataList) { float temp = data.getTemperature(); if (isValidFloat(temp)) { tempSum += temp; tempMax = Math.max(tempMax, temp); tempMin = Math.min(tempMin, temp); tempCount++; } float humidity = data.getHumidity(); if (isValidFloat(humidity)) { humiditySum += humidity; humidityMax = Math.max(humidityMax, humidity); humidityMin = Math.min(humidityMin, humidity); humidityCount++; } }
        if (tempCount > 0) { float tempAvg = tempSum / tempCount; binding.tvTempAvg.setText(String.format("%.1f °C", tempAvg)); binding.tvTempMax.setText(String.format("%.1f °C", tempMax)); binding.tvTempMin.setText(String.format("%.1f °C", tempMin)); } else { binding.tvTempAvg.setText("-- °C"); binding.tvTempMax.setText("-- °C"); binding.tvTempMin.setText("-- °C"); }
        if (humidityCount > 0) { float humidityAvg = humiditySum / humidityCount; binding.tvHumidityAvg.setText(String.format("%.1f %%", humidityAvg)); binding.tvHumidityMax.setText(String.format("%.1f %%", humidityMax)); binding.tvHumidityMin.setText(String.format("%.1f %%", humidityMin)); } else { binding.tvHumidityAvg.setText("-- %"); binding.tvHumidityMax.setText("-- %"); binding.tvHumidityMin.setText("-- %"); }
    }

    // Helper para verificar si un float es válido
    private boolean isValidFloat(float value) {
        return !Float.isNaN(value) && !Float.isInfinite(value);
    }


    // --- Configuración de Gráficos ---

    // Configuración para el gráfico de línea (histórico)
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
        xAxis.setDrawLabels(false); // Ocultar etiquetas numéricas del eje X
    }

    // Configuración para el gráfico de barras (promedios)
    private void setupBarChart() {
        BarChart chart = binding.chartTempHBar;
        chart.getDescription().setEnabled(false);
        chart.setDrawGridBackground(false);
        chart.setFitBars(true); // Ajustar ancho de barras
        chart.setNoDataText("Calculando promedios...");
        chart.setTouchEnabled(true); // Permitir interacción
        chart.setDragEnabled(true);
        chart.setScaleEnabled(true);

        XAxis xAxis = chart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f); // Una etiqueta por barra
        xAxis.setDrawLabels(true); // Mostrar etiquetas (horas)
        // El formato de las etiquetas se establece en updateBarChart

        chart.getAxisLeft().setAxisMinimum(0f); // Empezar eje Y en 0
        chart.getAxisRight().setEnabled(false); // Ocultar eje Y derecho
    }


    // --- Actualización de Datos en Gráficos ---

    // Actualiza el gráfico de línea histórico (CON VALORES VISIBLES)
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

        // --- MOSTRAR VALORES ---
        tempDataSet.setDrawValues(true); // ACTIVADO
        tempDataSet.setValueTextColor(Color.BLACK); // Color negro
        tempDataSet.setValueTextSize(9f); // Tamaño del texto
        // Formatear valor a 1 decimal
        tempDataSet.setValueFormatter(new ValueFormatter() {
            @Override
            public String getPointLabel(Entry entry) {
                return String.format(Locale.US, "%.1f", entry.getY());
            }
        });
        // ---------------------

        // --- ESTILO ---
        tempDataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER); // Curvas
        tempDataSet.setDrawFilled(true); // Relleno
        if (getContext() != null && Utils.getSDKInt() >= 18) {
            Drawable tempFillDrawable = ContextCompat.getDrawable(getContext(), R.drawable.fade_red);
            tempDataSet.setFillDrawable(tempFillDrawable);
        } else {
            tempDataSet.setFillColor(Color.RED); tempDataSet.setFillAlpha(50);
        }
        // -------------

        LineDataSet humidityDataSet = new LineDataSet(humidityEntries, "Humedad (%)");
        humidityDataSet.setColor(Color.BLUE);
        humidityDataSet.setLineWidth(2f);
        humidityDataSet.setCircleColor(Color.BLUE);
        humidityDataSet.setCircleRadius(2f);
        humidityDataSet.setDrawCircleHole(false);

        // --- MOSTRAR VALORES ---
        humidityDataSet.setDrawValues(true); // ACTIVADO
        humidityDataSet.setValueTextColor(Color.BLACK); // Color negro
        humidityDataSet.setValueTextSize(9f); // Tamaño del texto
        // Formatear valor a 1 decimal
        humidityDataSet.setValueFormatter(new ValueFormatter() {
            @Override
            public String getPointLabel(Entry entry) {
                // Puedes quitar el "%" si prefieres, ya está en la leyenda
                return String.format(Locale.US, "%.1f", entry.getY());
            }
        });
        // ---------------------

        // --- ESTILO ---
        humidityDataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER); // Curvas
        humidityDataSet.setDrawFilled(true); // Relleno
        if (getContext() != null && Utils.getSDKInt() >= 18) {
            Drawable humidityFillDrawable = ContextCompat.getDrawable(getContext(), R.drawable.fade_blue);
            humidityDataSet.setFillDrawable(humidityFillDrawable);
        } else {
            humidityDataSet.setFillColor(Color.BLUE); humidityDataSet.setFillAlpha(50);
        }
        // -------------

        LineData lineData = new LineData();
        if (!tempEntries.isEmpty()) lineData.addDataSet(tempDataSet);
        if (!humidityEntries.isEmpty()) lineData.addDataSet(humidityDataSet);

        binding.chartTempHLine.setData(lineData);
        binding.chartTempHLine.animateX(500);
        binding.chartTempHLine.invalidate();
    }


    // Actualiza el gráfico de barras de promedios (sin cambios)
    private void updateBarChart() {
        // ... (código igual a la versión anterior) ...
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
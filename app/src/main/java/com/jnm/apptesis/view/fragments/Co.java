package com.jnm.apptesis.view.fragments;

import android.content.Intent;
import android.graphics.Color;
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
import com.jnm.apptesis.controller.ExcelReader;
import com.jnm.apptesis.controller.GoogleDriveManager;
import com.jnm.apptesis.controller.RecommendationEngine;
import com.jnm.apptesis.databinding.FragmentCoBinding;
import com.jnm.apptesis.model.SensorData;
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

public class Co extends Fragment {

    private FragmentCoBinding binding;
    private List<SensorData> sensorDataList;
    private GoogleDriveManager driveManager;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private ExcelReader excelReader;
    private String currentCo2Status = "SIN DATOS";
    private String currentCo2Value = "-- ppm";
    private int colorPrimary;
    private static final String TAG = "CoFragment";

    // Formato de fecha corregido
    private static final DateTimeFormatter TIMESTAMP_FORMATTER = DateTimeFormatter.ofPattern("d/M/yyyy H:mm:ss");

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getContext() != null) {
            driveManager = new GoogleDriveManager(requireContext());
            excelReader = new ExcelReader(requireContext());
            colorPrimary = ContextCompat.getColor(getContext(), R.color.colorPrimary);
            Utils.init(getContext());
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentCoBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        setupSwipeToRefresh();
        setupClickListeners();

        if (getArguments() != null && getArguments().containsKey("fullSensorDataList")) {
            sensorDataList = (ArrayList<SensorData>) getArguments().getSerializable("fullSensorDataList");
            Log.d(TAG, "Datos recibidos de MainActivity: " + (sensorDataList != null ? sensorDataList.size() : 0) + " registros");
        } else {
            Log.e(TAG, "No se recibieron datos de MainActivity.");
            sensorDataList = new ArrayList<>();
        }

        setupCharts();

        if (sensorDataList == null || sensorDataList.isEmpty()) {
            clearUI();
        } else {
            updateUI();
            updateCharts();
        }
    }

    private void setupSwipeToRefresh() {
        if (getContext() != null && binding != null) {
            binding.swipeRefreshLayout.setColorSchemeColors(colorPrimary);
            binding.swipeRefreshLayout.setOnRefreshListener(this::loadData);
        }
    }

    private void setupClickListeners() {
        binding.cardRecommendation.setOnClickListener(v -> {
            Intent intent = new Intent(getActivity(), RecommendationDetailActivity.class);
            intent.putExtra("RECOMMENDATION_TYPE", "CO2");
            intent.putExtra("CURRENT_STATUS", currentCo2Status);
            intent.putExtra("CURRENT_VALUE", currentCo2Value);
            startActivity(intent);
        });
    }

    private void loadData() {
        if (driveManager == null || excelReader == null) {
            if (binding != null) binding.swipeRefreshLayout.setRefreshing(false);
            return;
        }
        showToast("Actualizando datos...");
        if (binding != null) {
            binding.swipeRefreshLayout.setRefreshing(true);
        }
        driveManager.downloadLatestExcel(new GoogleDriveManager.DownloadCallback() {
            @Override
            public void onSuccess(byte[] fileData) {
                InputStream inputStream = new ByteArrayInputStream(fileData);
                excelReader.readExcelData(inputStream, new ExcelReader.ExcelReadCallback() {
                    @Override
                    public void onSuccess(List<SensorData> data) {
                        if (binding == null || getContext() == null) return;
                        if (data == null || data.isEmpty()) {
                            showToast("No se encontraron datos.");
                            clearUI();
                        } else {
                            Log.d(TAG, "Datos CO2 cargados y parseados: " + data.size());
                            sensorDataList = data;
                            updateUI();
                            updateCharts();
                            showToast("Datos actualizados.");
                        }
                        binding.swipeRefreshLayout.setRefreshing(false);
                    }
                    @Override
                    public void onError(String error) {
                        if (binding == null || getContext() == null) return;
                        Log.e(TAG, "Error de ExcelReader: " + error);
                        showToast("Error al leer el archivo: " + error);
                        clearUI();
                        binding.swipeRefreshLayout.setRefreshing(false);
                    }
                });
            }
            @Override
            public void onError(String error) {
                mainHandler.post(() -> {
                    if (binding == null || getContext() == null) return;
                    Log.e(TAG, "Error descarga CO2: " + error);
                    showToast("Error al descargar datos: " + error);
                    clearUI();
                    binding.swipeRefreshLayout.setRefreshing(false);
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
                    dailyData.add(data); // Esto añadirá todas las filas del 10/11/2025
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
        binding.tvCo2Current.setText("-- ppm");
        binding.tvCo2Status.setText("Sin datos");
        binding.tvCo2Avg.setText("-- ppm");
        binding.tvCo2Max.setText("-- ppm");
        binding.tvCo2Min.setText("-- ppm");
        binding.tvCo2Recommendation.setText("No hay datos disponibles.");
        currentCo2Status = "SIN DATOS";
        currentCo2Value = "-- ppm";
        binding.chartCo2Line.clear();
        binding.chartCo2Line.setNoDataText("Esperando datos...");
        binding.chartCo2Line.invalidate();
        binding.chartCo2Bar.clear();
        binding.chartCo2Bar.setNoDataText("Esperando datos...");
        binding.chartCo2Bar.invalidate();
        if (getContext() != null) {
            binding.headerCo2Background.setBackgroundColor(ContextCompat.getColor(getContext(), R.color.colorPrimary));
        }
    }

    private void updateUI() {
        // ¡ACTUALIZADO! Llama al nuevo filtro
        List<SensorData> dailyData = filterDataForMostRecentDay(sensorDataList);
        Log.d(TAG, "Actualizando UI con " + dailyData.size() + " registros del día más reciente.");
        updateUI(dailyData);
    }

    private void updateUI(List<SensorData> dataList) {
        if (dataList == null || dataList.isEmpty() || getContext() == null || binding == null) {
            clearUI();
            return;
        }

        // 1. DATO ACTUAL (El último de la lista del día)
        SensorData lastData = dataList.get(dataList.size() - 1);
        float currentCO2 = lastData.getCo2();

        if (isValidFloat(currentCO2)) {
            currentCo2Value = String.format(Locale.getDefault(), "%.0f ppm", currentCO2);
            binding.tvCo2Current.setText(currentCo2Value);
        } else {
            currentCo2Value = "-- ppm";
            binding.tvCo2Current.setText(currentCo2Value);
        }

        binding.tvCo2Recommendation.setText(isValidFloat(currentCO2) ? RecommendationEngine.getCO2Recommendation(currentCO2) : "Datos insuficientes.");

        if (isValidFloat(currentCO2)) {
            String level = RecommendationEngine.getCO2Level(currentCO2);
            String statusText;
            switch (level) {
                case "high": statusText = "Malo"; currentCo2Status = "MALO"; break;
                case "medium": statusText = "Moderado"; currentCo2Status = "MODERADO"; break;
                default: statusText = "Bueno"; currentCo2Status = "BUENO"; break;
            }
            binding.tvCo2Status.setText(statusText);
        } else {
            binding.tvCo2Status.setText("Sin datos");
            currentCo2Status = "SIN DATOS";
        }

        // 2. ESTADÍSTICAS (Promedio, Max, Min del día más reciente)
        updateStatistics(dataList);
    }

    private void updateStatistics(List<SensorData> dataList) {
        if (dataList == null || dataList.isEmpty() || binding == null) {
            if(binding != null) {
                binding.tvCo2Avg.setText("-- ppm");
                binding.tvCo2Max.setText("-- ppm");
                binding.tvCo2Min.setText("-- ppm");
            }
            return;
        }

        float sum = 0, max = Float.NEGATIVE_INFINITY, min = Float.POSITIVE_INFINITY;
        int count = 0;
        for (SensorData data : dataList) {
            float co2 = data.getCo2();
            if (isValidFloat(co2)) {
                sum += co2;
                max = Math.max(max, co2);
                min = Math.min(min, co2);
                count++;
            }
        }

        if (count > 0) {
            float avg = sum / count;
            binding.tvCo2Avg.setText(String.format(Locale.getDefault(), "%.0f ppm", avg));
            binding.tvCo2Max.setText(String.format(Locale.getDefault(), "%.0f ppm", max));
            binding.tvCo2Min.setText(String.format(Locale.getDefault(), "%.0f ppm", min));
        } else {
            binding.tvCo2Avg.setText("-- ppm");
            binding.tvCo2Max.setText("-- ppm");
            binding.tvCo2Min.setText("-- ppm");
        }
    }

    private boolean isValidFloat(float value) {
        return !Float.isNaN(value) && !Float.isInfinite(value);
    }

    private void setupCharts() {
        LineChart lineChart = binding.chartCo2Line;
        lineChart.getDescription().setEnabled(false);
        lineChart.setDrawGridBackground(false);
        lineChart.setTouchEnabled(true);
        lineChart.setDragEnabled(true);
        lineChart.setScaleEnabled(true);
        lineChart.setPinchZoom(true);
        lineChart.setNoDataText("Cargando...");
        XAxis xAxisLine = lineChart.getXAxis();
        xAxisLine.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxisLine.setDrawGridLines(false);
        xAxisLine.setDrawLabels(false);

        BarChart barChart = binding.chartCo2Bar;
        barChart.getDescription().setEnabled(false);
        barChart.setDrawGridBackground(false);
        barChart.setFitBars(true);
        barChart.setNoDataText("Cargando...");
        barChart.setTouchEnabled(true);
        barChart.setDragEnabled(true);
        barChart.setScaleEnabled(true);
        XAxis xAxisBar = barChart.getXAxis();
        xAxisBar.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxisBar.setDrawGridLines(false);
        xAxisBar.setGranularity(1f);
        xAxisBar.setDrawLabels(true);

        barChart.getAxisLeft().setAxisMinimum(0f);
        barChart.getAxisRight().setEnabled(false);
    }

    private void updateCharts() {
        updateCharts(sensorDataList);
    }

    private void updateCharts(List<SensorData> dataList) {
        if (dataList == null || dataList.isEmpty() || binding == null) {
            clearCharts();
            return;
        }
        updateLineChart(dataList); // Gráfico de línea usa la lista completa

        // ¡ACTUALIZADO! El gráfico de barras SÍ usa el filtro del día más reciente
        List<SensorData> dailyData = filterDataForMostRecentDay(dataList);
        updateBarChart(dailyData);
    }

    private void clearCharts() {
        if (binding != null) {
            binding.chartCo2Line.clear();
            binding.chartCo2Line.setNoDataText("No hay datos históricos.");
            binding.chartCo2Line.invalidate();
            binding.chartCo2Bar.clear();
            binding.chartCo2Bar.setNoDataText("No hay datos por periodo.");
            binding.chartCo2Bar.invalidate();
        }
    }

    private void updateLineChart(List<SensorData> dataList) {
        if (getContext() == null || binding == null || dataList == null || dataList.isEmpty()) {
            clearCharts();
            return;
        }
        ArrayList<Entry> entries = new ArrayList<>();
        for (int i = 0; i < dataList.size(); i++) {
            float co2 = dataList.get(i).getCo2();
            if (isValidFloat(co2)) {
                entries.add(new Entry(i, co2));
            }
        }
        if (entries.isEmpty()) {
            if(binding != null) {
                clearCharts();
                binding.chartCo2Line.setNoDataText("No hay datos de CO2 válidos.");
                binding.chartCo2Line.invalidate();
            }
            return;
        }
        LineDataSet dataSet = new LineDataSet(entries, "Nivel de CO₂ (ppm) - Histórico");
        dataSet.setColor(colorPrimary);
        dataSet.setLineWidth(2f);
        dataSet.setCircleColor(colorPrimary);
        dataSet.setCircleRadius(2f);
        dataSet.setDrawCircleHole(false);
        dataSet.setDrawValues(true);
        dataSet.setValueTextColor(Color.BLACK);
        dataSet.setValueTextSize(9f);
        dataSet.setValueFormatter(new ValueFormatter() {
            @Override
            public String getPointLabel(Entry entry) {
                return String.format(Locale.US, "%.0f", entry.getY());
            }
        });
        dataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);
        dataSet.setDrawFilled(true);
        dataSet.setFillColor(colorPrimary);
        dataSet.setFillAlpha(60);
        LineData lineData = new LineData(dataSet);
        binding.chartCo2Line.setData(lineData);
        binding.chartCo2Line.animateX(500);
        binding.chartCo2Line.invalidate();
    }

    private void updateBarChart(List<SensorData> dataList) {
        if (getContext() == null || binding == null || dataList == null || dataList.isEmpty()) {
            if(binding != null) {
                binding.chartCo2Bar.clear();
                binding.chartCo2Bar.setNoDataText("No hay datos por periodo.");
                binding.chartCo2Bar.invalidate();
            }
            return;
        }
        Map<Integer, List<Float>> co2ByHour = new HashMap<>();
        int parseErrors = 0;
        Log.d(TAG, "Calculando promedios CO2 por hora para BarChart...");

        for (SensorData data : dataList) { // Usa la lista del DÍA MÁS RECIENTE
            try {
                String timestampString = data.getTimestamp();
                if (timestampString != null && !timestampString.isEmpty()) {
                    LocalDateTime timestamp = LocalDateTime.parse(timestampString, TIMESTAMP_FORMATTER);
                    int hour = timestamp.getHour();
                    if (isValidFloat(data.getCo2())) {
                        co2ByHour.computeIfAbsent(hour, k -> new ArrayList<>()).add(data.getCo2());
                    }
                }
            } catch (DateTimeParseException e) {
                parseErrors++; if (parseErrors < 5) Log.e(TAG, "Error parseo timestamp CO2 '" + data.getTimestamp()+"'");
            } catch (Exception e) { Log.e(TAG, "Error procesando timestamp CO2: "+e.getMessage()); }
        }
        if (parseErrors > 0) showToast("Advertencia: Algunas fechas/horas inválidas.");

        ArrayList<BarEntry> barEntries = new ArrayList<>();
        ArrayList<String> xAxisLabels = new ArrayList<>();
        List<Integer> sortedHours = co2ByHour.keySet().stream().sorted().collect(Collectors.toList());
        Log.d(TAG, "Horas CO2 encontradas: " + sortedHours);

        for (int i = 0; i < sortedHours.size(); i++) {
            int hour = sortedHours.get(i);
            List<Float> co2Values = co2ByHour.get(hour);
            float avgCo2 = Float.NaN; int count = 0;
            if (co2Values != null && !co2Values.isEmpty()) {
                float sum = 0;
                for(float co2 : co2Values) { if (isValidFloat(co2)) { sum += co2; count++; } }
                if (count > 0) avgCo2 = sum / count;
            }
            if (isValidFloat(avgCo2)) {
                barEntries.add(new BarEntry(i, avgCo2));
                xAxisLabels.add(String.format("%02d:00", hour));
            } else { Log.w(TAG, "Sin datos válidos CO2 hora " + hour); }
        }
        XAxis xAxis = binding.chartCo2Bar.getXAxis();
        if (!xAxisLabels.isEmpty()) {
            xAxis.setValueFormatter(new IndexAxisValueFormatter(xAxisLabels));
            xAxis.setLabelCount(Math.min(xAxisLabels.size(), 12));
            xAxis.setGranularity(1f); xAxis.setGranularityEnabled(true);
            if (xAxisLabels.size() > 8) { xAxis.setLabelRotationAngle(-45); } else { xAxis.setLabelRotationAngle(0); }
            xAxis.setAxisMinimum(-0.5f);
            xAxis.setAxisMaximum(barEntries.size() - 0.5f);
        } else {
            xAxis.setValueFormatter(null); xAxis.setLabelCount(0);
            xAxis.setAxisMinimum(0f); xAxis.setAxisMaximum(0f);
        }
        if (barEntries.isEmpty()) {
            if(binding != null) {
                binding.chartCo2Bar.clear();
                binding.chartCo2Bar.setNoDataText("No hay datos de promedios por periodo.");
                binding.chartCo2Bar.invalidate();
            }
            return;
        }
        BarDataSet barDataSet = new BarDataSet(barEntries, "CO₂ promedio (ppm) - Último Día");
        barDataSet.setColor(colorPrimary);
        barDataSet.setValueTextColor(Color.BLACK);
        barDataSet.setValueTextSize(10f);
        barDataSet.setDrawValues(true);
        barDataSet.setValueFormatter(new ValueFormatter() {
            @Override
            public String getBarLabel(BarEntry barEntry) {
                return isValidFloat(barEntry.getY()) ? String.format(Locale.US, "%.0f", barEntry.getY()) : "";
            }
        });
        BarData barData = new BarData(barDataSet);
        barData.setBarWidth(0.7f);
        binding.chartCo2Bar.setData(barData);
        Log.d(TAG, "Actualizando BarChart CO2 con " + barEntries.size() + " barras.");
        binding.chartCo2Bar.animateY(1000);
        binding.chartCo2Bar.invalidate();
    }

    private void showToast(String message) {
        if (getContext() != null) {
            Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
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
import com.jnm.apptesis.controller.RecommendationEngine;
import com.jnm.apptesis.controller.SheetDataLoader;
import com.jnm.apptesis.databinding.FragmentCoBinding;
import com.jnm.apptesis.model.DataRepository;
import com.jnm.apptesis.model.SensorData;
import com.jnm.apptesis.view.RecommendationDetailActivity;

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
    private SheetDataLoader dataLoader; // Cargador rápido
    private String currentCo2Status = "SIN DATOS";
    private String currentCo2Value = "-- ppm";
    private int colorPrimary;
    private static final String TAG = "CoFragment";

    private static final DateTimeFormatter TIMESTAMP_FORMATTER = DateTimeFormatter.ofPattern("d/M/yyyy H:mm:ss");

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getContext() != null) {
            dataLoader = new SheetDataLoader();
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

        // --- CAMBIO: Leer del Repositorio ---
        sensorDataList = DataRepository.getInstance().getSensorData();

        setupCharts();

        if (sensorDataList == null || sensorDataList.isEmpty()) {
            Log.w(TAG, "Repositorio vacío en Co");
            clearUI();
        } else {
            Log.d(TAG, "Datos en Co: " + sensorDataList.size());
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

    // --- Carga Rápida JSON ---
    private void loadData() {
        if (binding != null) binding.swipeRefreshLayout.setRefreshing(true);

        dataLoader.fetchLatestData(new SheetDataLoader.DataLoadCallback() {
            @Override
            public void onSuccess(ArrayList<SensorData> data) {
                if (binding == null || getContext() == null) return;

                DataRepository.getInstance().setSensorData(data);
                sensorDataList = data;
                updateUI();
                updateCharts();

                binding.swipeRefreshLayout.setRefreshing(false);
                showToast("Datos actualizados");
            }

            @Override
            public void onError(String error) {
                if (binding == null || getContext() == null) return;
                showToast("Error: " + error);
                binding.swipeRefreshLayout.setRefreshing(false);
            }
        });
    }

    private List<SensorData> filterDataForMostRecentDay(List<SensorData> allData) {
        ArrayList<SensorData> dailyData = new ArrayList<>();
        if (allData == null || allData.isEmpty()) return dailyData;

        LocalDate mostRecentDate = null;
        try {
            String lastTimestampStr = allData.get(allData.size() - 1).getTimestamp();
            mostRecentDate = LocalDateTime.parse(lastTimestampStr, TIMESTAMP_FORMATTER).toLocalDate();
        } catch (Exception e) {
            dailyData.add(allData.get(allData.size() - 1));
            return dailyData;
        }

        for (SensorData data : allData) {
            try {
                LocalDateTime timestamp = LocalDateTime.parse(data.getTimestamp(), TIMESTAMP_FORMATTER);
                if (timestamp.toLocalDate().isEqual(mostRecentDate)) {
                    dailyData.add(data);
                }
            } catch (Exception e) { }
        }

        if (dailyData.isEmpty() && !allData.isEmpty()) {
            dailyData.add(allData.get(allData.size() - 1));
        }
        return dailyData;
    }

    private void clearUI() {
        if (binding == null) return;
        binding.tvCo2Current.setText("-- ppm");
        binding.tvCo2Status.setText("Sin datos");
        binding.tvCo2Avg.setText("-- ppm"); binding.tvCo2Max.setText("-- ppm"); binding.tvCo2Min.setText("-- ppm");
        binding.tvCo2Recommendation.setText("No hay datos disponibles.");
        currentCo2Status = "SIN DATOS";
        currentCo2Value = "-- ppm";
        binding.chartCo2Line.clear();
        binding.chartCo2Bar.clear();
    }

    private void updateUI() {
        List<SensorData> dailyData = filterDataForMostRecentDay(sensorDataList);
        updateUI(dailyData);
    }

    private void updateUI(List<SensorData> dataList) {
        if (dataList == null || dataList.isEmpty() || getContext() == null || binding == null) {
            clearUI();
            return;
        }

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
            switch (level) {
                case "high": binding.tvCo2Status.setText("Malo"); currentCo2Status = "MALO"; break;
                case "medium": binding.tvCo2Status.setText("Moderado"); currentCo2Status = "MODERADO"; break;
                default: binding.tvCo2Status.setText("Bueno"); currentCo2Status = "BUENO"; break;
            }
        } else {
            binding.tvCo2Status.setText("Sin datos");
            currentCo2Status = "SIN DATOS";
        }
        updateStatistics(dataList);
    }

    private void updateStatistics(List<SensorData> dataList) {
        if (dataList == null || dataList.isEmpty() || binding == null) return;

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
        }
    }

    private boolean isValidFloat(float value) {
        return !Float.isNaN(value) && !Float.isInfinite(value);
    }

    private void setupCharts() {
        LineChart lineChart = binding.chartCo2Line;
        lineChart.getDescription().setEnabled(false);
        lineChart.setDrawGridBackground(false);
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
        XAxis xAxisBar = barChart.getXAxis();
        xAxisBar.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxisBar.setDrawGridLines(false);
        xAxisBar.setGranularity(1f);

        barChart.getAxisLeft().setAxisMinimum(0f);
        barChart.getAxisRight().setEnabled(false);
    }

    private void updateCharts() {
        if (sensorDataList == null || sensorDataList.isEmpty()) return;
        updateLineChart(sensorDataList);
        updateBarChart(filterDataForMostRecentDay(sensorDataList));
    }

    private void updateLineChart(List<SensorData> dataList) {
        if (getContext() == null || binding == null || dataList.isEmpty()) return;
        ArrayList<Entry> entries = new ArrayList<>();
        for (int i = 0; i < dataList.size(); i++) {
            float co2 = dataList.get(i).getCo2();
            if (isValidFloat(co2)) entries.add(new Entry(i, co2));
        }
        if (entries.isEmpty()) return;

        LineDataSet dataSet = new LineDataSet(entries, "CO₂ Histórico");
        dataSet.setColor(colorPrimary);
        dataSet.setDrawCircles(false);
        dataSet.setDrawValues(false);
        dataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);
        dataSet.setDrawFilled(true);
        dataSet.setFillColor(colorPrimary);
        dataSet.setFillAlpha(60);

        LineData lineData = new LineData(dataSet);
        binding.chartCo2Line.setData(lineData);
        binding.chartCo2Line.invalidate();
    }

    private void updateBarChart(List<SensorData> dataList) {
        if (getContext() == null || binding == null || dataList.isEmpty()) return;
        Map<Integer, List<Float>> co2ByHour = new HashMap<>();

        for (SensorData data : dataList) {
            try {
                LocalDateTime timestamp = LocalDateTime.parse(data.getTimestamp(), TIMESTAMP_FORMATTER);
                int hour = timestamp.getHour();
                if (isValidFloat(data.getCo2())) {
                    co2ByHour.computeIfAbsent(hour, k -> new ArrayList<>()).add(data.getCo2());
                }
            } catch (Exception e) { }
        }

        ArrayList<BarEntry> barEntries = new ArrayList<>();
        ArrayList<String> xAxisLabels = new ArrayList<>();
        List<Integer> sortedHours = co2ByHour.keySet().stream().sorted().collect(Collectors.toList());

        for (int i = 0; i < sortedHours.size(); i++) {
            int hour = sortedHours.get(i);
            List<Float> values = co2ByHour.get(hour);
            float sum = 0; int count = 0;
            for(float v : values) { sum += v; count++; }

            if (count > 0) {
                barEntries.add(new BarEntry(i, sum / count));
                xAxisLabels.add(String.format("%02d:00", hour));
            }
        }

        XAxis xAxis = binding.chartCo2Bar.getXAxis();
        if (!xAxisLabels.isEmpty()) {
            xAxis.setValueFormatter(new IndexAxisValueFormatter(xAxisLabels));
            xAxis.setLabelCount(Math.min(xAxisLabels.size(), 8));
        }

        BarDataSet barDataSet = new BarDataSet(barEntries, "CO₂ Promedio por Hora");
        barDataSet.setColor(colorPrimary);
        barDataSet.setDrawValues(false);
        BarData barData = new BarData(barDataSet);
        binding.chartCo2Bar.setData(barData);
        binding.chartCo2Bar.invalidate();
    }

    private void showToast(String message) {
        if (getContext() != null) Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
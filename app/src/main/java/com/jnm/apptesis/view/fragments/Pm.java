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

import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.jnm.apptesis.R;
import com.jnm.apptesis.controller.RecommendationEngine;
import com.jnm.apptesis.controller.SheetDataLoader;
import com.jnm.apptesis.databinding.FragmentPmBinding;
import com.jnm.apptesis.model.DataRepository;
import com.jnm.apptesis.model.SensorData;
import com.jnm.apptesis.view.RecommendationDetailActivity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class Pm extends Fragment {

    private FragmentPmBinding binding;
    private List<SensorData> sensorDataList;
    private SheetDataLoader dataLoader;
    private String currentPmStatus = "SIN DATOS";
    private String currentPmValue = "-- µg/m³";
    private static final String TAG = "PmFragment";

    private static final DateTimeFormatter TIMESTAMP_FORMATTER = DateTimeFormatter.ofPattern("d/M/yyyy H:mm:ss");

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getContext() != null) {
            dataLoader = new SheetDataLoader();
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentPmBinding.inflate(inflater, container, false);
        binding.cardRecommendationPm.setOnClickListener(v -> {
            Intent intent = new Intent(getActivity(), RecommendationDetailActivity.class);
            intent.putExtra("RECOMMENDATION_TYPE", "PM25");
            intent.putExtra("CURRENT_STATUS", currentPmStatus);
            intent.putExtra("CURRENT_VALUE", currentPmValue);
            startActivity(intent);
        });
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        sensorDataList = DataRepository.getInstance().getSensorData();
        setupSwipeRefresh();
        setupCharts();

        if (sensorDataList == null || sensorDataList.isEmpty()) {
            clearUI();
        } else {
            updateUI();
            updateCharts();
        }
    }

    private void setupSwipeRefresh() {
        binding.swipeRefreshLayoutPm.setOnRefreshListener(this::autoLoadData);
        binding.swipeRefreshLayoutPm.setColorSchemeResources(R.color.colorPrimary, R.color.colorAccent);
    }

    private void autoLoadData() {
        if (binding != null) binding.swipeRefreshLayoutPm.setRefreshing(true);
        dataLoader.fetchLatestData(new SheetDataLoader.DataLoadCallback() {
            @Override
            public void onSuccess(ArrayList<SensorData> data) {
                if (binding == null || getContext() == null) return;
                DataRepository.getInstance().setSensorData(data);
                sensorDataList = data;
                updateUI();
                updateCharts();
                binding.swipeRefreshLayoutPm.setRefreshing(false);
                showToast("Datos actualizados");
            }
            @Override
            public void onError(String error) {
                if (binding == null || getContext() == null) return;
                showToast("Error: " + error);
                binding.swipeRefreshLayoutPm.setRefreshing(false);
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
            } catch (Exception e) {}
        }
        if (dailyData.isEmpty() && !allData.isEmpty()) {
            dailyData.add(allData.get(allData.size() - 1));
        }
        return dailyData;
    }

    private void clearUI() {
        if (binding == null) return;
        binding.tvPm25Current.setText("-- µg/m³");
        binding.tvPm10Current.setText("-- µg/m³");
        currentPmStatus = "SIN DATOS";
        binding.tvPm25Avg.setText("--"); binding.tvPm25Max.setText("--"); binding.tvPm25Min.setText("--");
        binding.tvPm10Avg.setText("--"); binding.tvPm10Max.setText("--"); binding.tvPm10Min.setText("--");
        binding.chartPmLine.clear();
        binding.chartPmPie.clear();
    }

    private void showToast(String message) {
        if (isAdded() && getContext() != null) {
            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
        }
    }

    private void updateUI() {
        List<SensorData> dailyData = filterDataForMostRecentDay(sensorDataList);
        if (dailyData.isEmpty() || getContext() == null || binding == null) {
            clearUI();
            return;
        }

        SensorData lastData = dailyData.get(dailyData.size() - 1);
        float currentPM25 = lastData.getPm25();
        float currentPM10 = lastData.getPm10();

        currentPmValue = String.format(Locale.US, "%.1f µg/m³", currentPM25);
        binding.tvPm25Current.setText(currentPmValue);
        binding.tvPm10Current.setText(String.format(Locale.US, "%.1f µg/m³", currentPM10));
        binding.tvPmRecommendation.setText(RecommendationEngine.getPMRecommendation(currentPM25));

        if (currentPM25 < 12) { binding.tvPmStatus.setText("Calidad buena"); currentPmStatus = "BUENO";
        } else if (currentPM25 < 35.4) { binding.tvPmStatus.setText("Calidad moderada"); currentPmStatus = "MODERADO";
        } else { binding.tvPmStatus.setText("Calidad dañina"); currentPmStatus = "MALO"; }

        float sum_pm25 = 0, max_pm25 = Float.NEGATIVE_INFINITY, min_pm25 = Float.POSITIVE_INFINITY;
        float sum_pm10 = 0, max_pm10 = Float.NEGATIVE_INFINITY, min_pm10 = Float.POSITIVE_INFINITY;
        int count25 = 0, count10 = 0;

        for (SensorData data : dailyData) {
            if (!Float.isNaN(data.getPm25())) { sum_pm25 += data.getPm25(); max_pm25 = Math.max(max_pm25, data.getPm25()); min_pm25 = Math.min(min_pm25, data.getPm25()); count25++; }
            if (!Float.isNaN(data.getPm10())) { sum_pm10 += data.getPm10(); max_pm10 = Math.max(max_pm10, data.getPm10()); min_pm10 = Math.min(min_pm10, data.getPm10()); count10++; }
        }

        if (count25 > 0) {
            binding.tvPm25Avg.setText(String.format(Locale.US, "%.1f", sum_pm25 / count25));
            binding.tvPm25Max.setText(String.format(Locale.US, "%.1f", max_pm25));
            binding.tvPm25Min.setText(String.format(Locale.US, "%.1f", min_pm25));
        }
        if (count10 > 0) {
            binding.tvPm10Avg.setText(String.format(Locale.US, "%.1f", sum_pm10 / count10));
            binding.tvPm10Max.setText(String.format(Locale.US, "%.1f", max_pm10));
            binding.tvPm10Min.setText(String.format(Locale.US, "%.1f", min_pm10));
        }
    }

    private void setupCharts() {
        binding.chartPmLine.getDescription().setEnabled(false);
        binding.chartPmLine.setNoDataText("Cargando...");
        binding.chartPmPie.getDescription().setEnabled(false);
        binding.chartPmPie.setNoDataText("Cargando...");
    }

    private void updateCharts() {
        if (sensorDataList == null || sensorDataList.isEmpty()) return;
        updateLineChart(sensorDataList);
        updatePieChart(filterDataForMostRecentDay(sensorDataList));
    }

    // --- GRÁFICO DE LÍNEA CORREGIDO (PROBLEMA 4) ---
    private void updateLineChart(List<SensorData> dataList) {
        if (getContext() == null || binding == null || dataList.isEmpty()) return;

        ArrayList<Entry> entriesPM25 = new ArrayList<>();
        ArrayList<Entry> entriesPM10 = new ArrayList<>();

        for (int i = 0; i < dataList.size(); i++) {
            SensorData data = dataList.get(i);
            float pm25 = data.getPm25();
            if (!Float.isNaN(pm25)) {
                entriesPM25.add(new Entry(i, pm25));
            }
            float pm10 = data.getPm10();
            if (!Float.isNaN(pm10)) {
                entriesPM10.add(new Entry(i, pm10));
            }
        }

        LineDataSet dataSetPM25 = new LineDataSet(entriesPM25, "PM2.5 (Histórico)");
        dataSetPM25.setColor(ContextCompat.getColor(getContext(), R.color.colorPrimaryDark));
        dataSetPM25.setDrawCircles(false);
        dataSetPM25.setDrawValues(false);
        dataSetPM25.setDrawFilled(true);
        dataSetPM25.setFillColor(ContextCompat.getColor(getContext(), R.color.colorPrimaryDark));
        dataSetPM25.setFillAlpha(50);

        LineDataSet dataSetPM10 = new LineDataSet(entriesPM10, "PM10 (Histórico)");
        dataSetPM10.setColor(ContextCompat.getColor(getContext(), R.color.colorAccent));
        dataSetPM10.setDrawCircles(false);
        dataSetPM10.setDrawValues(false);

        LineData lineData = new LineData();
        if (!entriesPM25.isEmpty()) lineData.addDataSet(dataSetPM25);
        if (!entriesPM10.isEmpty()) lineData.addDataSet(dataSetPM10);

        if (lineData.getDataSetCount() == 0) {
            binding.chartPmLine.clear();
            return;
        }

        binding.chartPmLine.setData(lineData);
        binding.chartPmLine.invalidate();
    }
    // --- FIN GRÁFICO DE LÍNEA CORREGIDO ---

    private void updatePieChart(List<SensorData> dataList) {
        if (getContext() == null || binding == null || dataList.isEmpty()) return;

        int good = 0, moderate = 0, unhealthy = 0;
        for (SensorData data : dataList) {
            float val = data.getPm25();
            if (Float.isNaN(val)) continue;
            if (val < 12) good++;
            else if (val < 35.4) moderate++;
            else unhealthy++;
        }
        ArrayList<PieEntry> entries = new ArrayList<>();
        if (good > 0) entries.add(new PieEntry(good, "Bueno"));
        if (moderate > 0) entries.add(new PieEntry(moderate, "Moderado"));
        if (unhealthy > 0) entries.add(new PieEntry(unhealthy, "Dañino"));

        if (entries.isEmpty()) {
            binding.chartPmPie.clear();
            return;
        }

        PieDataSet dataSet = new PieDataSet(entries, "Calidad Aire (Últ. Día)");
        dataSet.setColors(
                ContextCompat.getColor(getContext(), R.color.status_good),
                ContextCompat.getColor(getContext(), R.color.status_moderate),
                ContextCompat.getColor(getContext(), R.color.status_bad)
        );
        dataSet.setValueTextColor(Color.WHITE);
        dataSet.setValueTextSize(12f);

        binding.chartPmPie.setData(new PieData(dataSet));
        binding.chartPmPie.setCenterText("Calidad\n(Últ. Día)");
        binding.chartPmPie.invalidate();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
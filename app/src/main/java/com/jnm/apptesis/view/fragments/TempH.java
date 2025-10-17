package com.jnm.apptesis.view.fragments;

import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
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
import com.jnm.apptesis.databinding.FragmentTempHBinding;
import com.jnm.apptesis.model.SensorData;
import com.jnm.apptesis.controller.ExcelReader;
import com.jnm.apptesis.controller.GoogleDriveManager;
import com.jnm.apptesis.controller.RecommendationEngine;

import java.util.ArrayList;
import java.util.List;

public class TempH extends Fragment {

    private FragmentTempHBinding binding;
    private List<SensorData> sensorDataList;
    private GoogleDriveManager driveManager;
    private Handler mainHandler;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mainHandler = new Handler(Looper.getMainLooper());
        driveManager = new GoogleDriveManager(requireContext());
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
        setupClickListeners();
        setupCharts();

        // Cargar datos automáticamente al abrir el fragment
        autoLoadData();
    }

    private void setupClickListeners() {
        binding.btnLoadExcel.setOnClickListener(v -> autoLoadData());
    }

    private void autoLoadData() {
        showToast("Descargando datos desde Google Drive...");
        binding.btnLoadExcel.setEnabled(false);
        binding.btnLoadExcel.setText("⏳ Descargando...");

        driveManager.downloadLatestExcel(new GoogleDriveManager.DownloadCallback() {
            @Override
            public void onSuccess(byte[] fileData) {
                mainHandler.post(() -> {
                    sensorDataList = ExcelReader.readExcelFromBytes(fileData);

                    if (sensorDataList.isEmpty()) {
                        showToast("No se encontraron datos en el archivo");
                    } else {
                        updateUI();
                        updateCharts();
                        showToast("✅ Datos cargados: " + sensorDataList.size() + " registros");
                    }

                    binding.btnLoadExcel.setEnabled(true);
                    binding.btnLoadExcel.setText("🔄 Actualizar Datos");
                });
            }

            @Override
            public void onError(String error) {
                mainHandler.post(() -> {
                    showToast("Error: " + error);
                    binding.btnLoadExcel.setEnabled(true);
                    binding.btnLoadExcel.setText("🔄 Reintentar");
                });
            }
        });
    }

    private void showToast(String message) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
    }

    private void updateUI() {
        if (sensorDataList == null || sensorDataList.isEmpty()) return;

        SensorData lastData = sensorDataList.get(sensorDataList.size() - 1);
        float currentTemp = lastData.getTemperature();
        float currentHumidity = lastData.getHumidity();

        binding.tvTempCurrent.setText(String.format("%.1f °C", currentTemp));
        binding.tvHumidityCurrent.setText(String.format("%.1f %%", currentHumidity));

        String recommendation = RecommendationEngine.getTempHumidityRecommendation(currentTemp, currentHumidity);
        binding.tvTempRecommendation.setText(recommendation);

        if (currentTemp >= 18 && currentTemp <= 26 && currentHumidity >= 30 && currentHumidity <= 60) {
            binding.tvTempStatus.setText("✅ Condiciones ambientales óptimas");
        } else {
            binding.tvTempStatus.setText("⚠️ Condiciones fuera del rango ideal");
        }

        float sumTemp = 0, maxTemp = Float.MIN_VALUE, minTemp = Float.MAX_VALUE;
        float sumHumidity = 0, maxHumidity = Float.MIN_VALUE, minHumidity = Float.MAX_VALUE;

        for (SensorData data : sensorDataList) {
            float temp = data.getTemperature();
            float humidity = data.getHumidity();
            sumTemp += temp;
            maxTemp = Math.max(maxTemp, temp);
            minTemp = Math.min(minTemp, temp);
            sumHumidity += humidity;
            maxHumidity = Math.max(maxHumidity, humidity);
            minHumidity = Math.min(minHumidity, humidity);
        }

        float avgTemp = sumTemp / sensorDataList.size();
        float avgHumidity = sumHumidity / sensorDataList.size();

        binding.tvTempAvg.setText(String.format("%.1f °C", avgTemp));
        binding.tvTempMax.setText(String.format("%.1f °C", maxTemp));
        binding.tvTempMin.setText(String.format("%.1f °C", minTemp));
        binding.tvHumidityAvg.setText(String.format("%.1f %%", avgHumidity));
        binding.tvHumidityMax.setText(String.format("%.1f %%", maxHumidity));
        binding.tvHumidityMin.setText(String.format("%.1f %%", minHumidity));
    }

    private void setupCharts() {
        setupLineChart(binding.chartTempHumidityLine);
        setupBarChart(binding.chartTempBar);
    }

    private void setupLineChart(LineChart chart) {
        chart.getDescription().setEnabled(false);
        chart.setDrawGridBackground(false);
        chart.setTouchEnabled(true);
        chart.setDragEnabled(true);
        chart.setScaleEnabled(true);
        chart.setPinchZoom(true);

        XAxis xAxis = chart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
    }

    private void setupBarChart(BarChart chart) {
        chart.getDescription().setEnabled(false);
        chart.setDrawGridBackground(false);
        chart.setTouchEnabled(true);
        chart.setDragEnabled(true);
        chart.setScaleEnabled(true);

        XAxis xAxis = chart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
    }

    private void updateCharts() {
        if (sensorDataList == null || sensorDataList.isEmpty()) return;

        updateLineChart();
        updateBarChart();
    }

    private void updateLineChart() {
        ArrayList<Entry> entriesTemp = new ArrayList<>();
        ArrayList<Entry> entriesHumidity = new ArrayList<>();

        for (int i = 0; i < sensorDataList.size(); i++) {
            entriesTemp.add(new Entry(i, sensorDataList.get(i).getTemperature()));
            entriesHumidity.add(new Entry(i, sensorDataList.get(i).getHumidity()));
        }

        LineDataSet dataSetTemp = new LineDataSet(entriesTemp, "Temperatura (°C)");
        dataSetTemp.setColor(Color.rgb(0, 188, 212));
        dataSetTemp.setLineWidth(2.5f);
        dataSetTemp.setCircleColor(Color.rgb(0, 188, 212));
        dataSetTemp.setCircleRadius(3f);
        dataSetTemp.setDrawCircleHole(false);
        dataSetTemp.setValueTextSize(10f);
        dataSetTemp.setDrawFilled(true);
        dataSetTemp.setFillColor(Color.rgb(0, 188, 212));
        dataSetTemp.setFillAlpha(50);

        LineDataSet dataSetHumidity = new LineDataSet(entriesHumidity, "Humedad (%)");
        dataSetHumidity.setColor(Color.rgb(3, 169, 244));
        dataSetHumidity.setLineWidth(2.5f);
        dataSetHumidity.setCircleColor(Color.rgb(3, 169, 244));
        dataSetHumidity.setCircleRadius(3f);
        dataSetHumidity.setDrawCircleHole(false);
        dataSetHumidity.setValueTextSize(10f);

        LineData lineData = new LineData(dataSetTemp, dataSetHumidity);
        binding.chartTempHumidityLine.setData(lineData);
        binding.chartTempHumidityLine.animateX(1000);
        binding.chartTempHumidityLine.invalidate();
    }

    private void updateBarChart() {
        ArrayList<BarEntry> entriesTemp = new ArrayList<>();
        int step = Math.max(1, sensorDataList.size() / 10);

        for (int i = 0; i < sensorDataList.size(); i += step) {
            float sum = 0;
            int count = 0;
            for (int j = i; j < Math.min(i + step, sensorDataList.size()); j++) {
                sum += sensorDataList.get(j).getTemperature();
                count++;
            }
            float avg = sum / count;
            entriesTemp.add(new BarEntry(i, avg));
        }

        BarDataSet dataSet = new BarDataSet(entriesTemp, "Temperatura promedio por periodo");
        dataSet.setColor(Color.rgb(0, 188, 212));
        dataSet.setValueTextSize(10f);

        BarData barData = new BarData(dataSet);
        barData.setBarWidth(0.9f);

        binding.chartTempBar.setData(barData);
        binding.chartTempBar.animateY(1000);
        binding.chartTempBar.invalidate();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
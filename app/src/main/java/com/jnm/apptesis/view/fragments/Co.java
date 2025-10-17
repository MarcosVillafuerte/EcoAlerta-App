package com.jnm.apptesis.view.fragments;

import android.content.Intent;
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
import com.jnm.apptesis.databinding.FragmentCoBinding;
import com.jnm.apptesis.model.SensorData;
import com.jnm.apptesis.controller.ExcelReader;
import com.jnm.apptesis.controller.GoogleDriveManager;
import com.jnm.apptesis.controller.RecommendationEngine;
import com.jnm.apptesis.view.RecommendationDetailActivity;

import java.util.ArrayList;
import java.util.List;

public class Co extends Fragment {

    private FragmentCoBinding binding;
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
        binding = FragmentCoBinding.inflate(inflater, container, false);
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

        // AÑADE ESTO: Listener para la tarjeta de recomendación
        binding.cardRecommendation.setOnClickListener(v -> {
            if (sensorDataList != null && !sensorDataList.isEmpty()) {
                // Obtenemos el último dato para decidir qué recomendación mostrar
                SensorData lastData = sensorDataList.get(sensorDataList.size() - 1);
                float currentCO2 = lastData.getCo2();

                String level;
                if (currentCO2 > 2000) {
                    level = "high";
                } else if (currentCO2 > 1000) {
                    level = "medium";
                } else {
                    level = "low";
                }

                Intent intent = new Intent(getActivity(), RecommendationDetailActivity.class);
                intent.putExtra(RecommendationDetailActivity.EXTRA_LEVEL, level);
                startActivity(intent);
            } else {
                showToast("Carga primero los datos para ver más detalles.");
            }
        });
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
        float currentCO2 = lastData.getCo2();

        binding.tvCo2Current.setText(String.format("%.1f ppm", currentCO2));

        String recommendation = RecommendationEngine.getCO2Recommendation(currentCO2);
        binding.tvCo2Recommendation.setText(recommendation);

        if (currentCO2 < 1000) {
            binding.tvCo2Status.setText("✅ Calidad del aire óptima");
        } else if (currentCO2 < 2000) {
            binding.tvCo2Status.setText("⚠️ Calidad moderada");
        } else {
            binding.tvCo2Status.setText("🚨 Requiere atención");
        }

        float sum = 0, max = Float.MIN_VALUE, min = Float.MAX_VALUE;
        for (SensorData data : sensorDataList) {
            float co2 = data.getCo2();
            sum += co2;
            max = Math.max(max, co2);
            min = Math.min(min, co2);
        }
        float avg = sum / sensorDataList.size();

        binding.tvCo2Avg.setText(String.format("%.1f ppm", avg));
        binding.tvCo2Max.setText(String.format("%.1f ppm", max));
        binding.tvCo2Min.setText(String.format("%.1f ppm", min));
    }

    private void setupCharts() {
        setupLineChart(binding.chartCo2Line);
        setupBarChart(binding.chartCo2Bar);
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
        ArrayList<Entry> entries = new ArrayList<>();

        for (int i = 0; i < sensorDataList.size(); i++) {
            entries.add(new Entry(i, sensorDataList.get(i).getCo2()));
        }

        LineDataSet dataSet = new LineDataSet(entries, "Nivel de CO₂ (ppm)");
        dataSet.setColor(Color.rgb(255, 152, 0));
        dataSet.setLineWidth(2.5f);
        dataSet.setCircleColor(Color.rgb(255, 152, 0));
        dataSet.setCircleRadius(4f);
        dataSet.setDrawCircleHole(false);
        dataSet.setValueTextSize(10f);
        dataSet.setDrawFilled(true);
        dataSet.setFillColor(Color.rgb(255, 152, 0));
        dataSet.setFillAlpha(50);

        LineData lineData = new LineData(dataSet);
        binding.chartCo2Line.setData(lineData);
        binding.chartCo2Line.animateX(1000);
        binding.chartCo2Line.invalidate();
    }

    private void updateBarChart() {
        ArrayList<BarEntry> entries = new ArrayList<>();

        int step = Math.max(1, sensorDataList.size() / 10);

        for (int i = 0; i < sensorDataList.size(); i += step) {
            entries.add(new BarEntry(i, sensorDataList.get(i).getCo2()));
        }

        BarDataSet dataSet = new BarDataSet(entries, "CO₂ por periodo");
        dataSet.setColor(Color.rgb(255, 152, 0));
        dataSet.setValueTextSize(10f);

        BarData barData = new BarData(dataSet);
        barData.setBarWidth(0.9f);

        binding.chartCo2Bar.setData(barData);
        binding.chartCo2Bar.animateY(1000);
        binding.chartCo2Bar.invalidate();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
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
import com.jnm.apptesis.databinding.FragmentPmBinding;
import com.jnm.apptesis.model.SensorData;
import com.jnm.apptesis.controller.ExcelReader;
import com.jnm.apptesis.controller.GoogleDriveManager;
import com.jnm.apptesis.controller.RecommendationEngine;
import com.jnm.apptesis.view.RecommendationDetailActivity;
import com.jnm.apptesis.R;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class Pm extends Fragment {

    private FragmentPmBinding binding;
    private List<SensorData> sensorDataList;
    private GoogleDriveManager driveManager;
    private Handler mainHandler;
    private ExcelReader excelReader;
    private String currentPmStatus = "SIN DATOS";
    private String currentPmValue = "-- µg/m³";
    private static final String TAG = "PmFragment";

    // Formato de fecha corregido
    private static final DateTimeFormatter TIMESTAMP_FORMATTER = DateTimeFormatter.ofPattern("d/M/yyyy H:mm:ss");

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mainHandler = new Handler(Looper.getMainLooper());
        if (getContext() != null) {
            driveManager = new GoogleDriveManager(requireContext());
            excelReader = new ExcelReader(requireContext());
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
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
        if (getArguments() != null && getArguments().containsKey("fullSensorDataList")) {
            sensorDataList = (ArrayList<SensorData>) getArguments().getSerializable("fullSensorDataList");
            Log.d(TAG, "Datos recibidos de MainActivity: " + (sensorDataList != null ? sensorDataList.size() : 0) + " registros");
        } else {
            Log.e(TAG, "No se recibieron datos de MainActivity.");
            sensorDataList = new ArrayList<>();
        }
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
        binding.swipeRefreshLayoutPm.setColorSchemeResources(
                R.color.colorPrimary,
                R.color.colorAccent
        );
    }

    private void autoLoadData() {
        if (driveManager == null || excelReader == null) {
            if (binding != null) binding.swipeRefreshLayoutPm.setRefreshing(false);
            return;
        }
        if (!binding.swipeRefreshLayoutPm.isRefreshing()) {
            showToast("Descargando datos...");
        }
        binding.swipeRefreshLayoutPm.setRefreshing(true);
        driveManager.downloadLatestExcel(new GoogleDriveManager.DownloadCallback() {
            @Override
            public void onSuccess(byte[] fileData) {
                Log.d(TAG, "Descarga de Drive exitosa. Bytes: " + fileData.length);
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
                            updateCharts();
                            showToast("Datos cargados");
                        }
                        binding.swipeRefreshLayoutPm.setRefreshing(false);
                    }
                    @Override
                    public void onError(String error) {
                        if (binding == null || getContext() == null) return;
                        Log.e(TAG, "Error de ExcelReader: " + error);
                        showToast("Error al leer el archivo: " + error);
                        clearUI();
                        binding.swipeRefreshLayoutPm.setRefreshing(false);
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
                    binding.swipeRefreshLayoutPm.setRefreshing(false);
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
        binding.tvPm25Current.setText("-- µg/m³");
        binding.tvPm10Current.setText("-- µg/m³");
        binding.tvPmStatus.setText("Sin datos");
        binding.tvPmRecommendation.setText("No hay datos disponibles.");
        binding.tvPm25Avg.setText("-- µg/m³");
        binding.tvPm25Max.setText("-- µg/m³");
        binding.tvPm25Min.setText("-- µg/m³");
        binding.tvPm10Avg.setText("-- µg/m³");
        binding.tvPm10Max.setText("-- µg/m³");
        binding.tvPm10Min.setText("-- µg/m³");
        currentPmStatus = "SIN DATOS";
        currentPmValue = "-- µg/m³";
        binding.chartPmLine.clear();
        binding.chartPmLine.setNoDataText("Esperando datos...");
        binding.chartPmLine.invalidate();
        binding.chartPmPie.clear();
        binding.chartPmPie.setNoDataText("Esperando datos...");
        binding.chartPmPie.invalidate();
    }

    private void showToast(String message) {
        if (isAdded() && getContext() != null) {
            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
        }
    }

    private void updateUI() {
        // --- LÓGICA MODIFICADA ---
        // 1. ¡ACTUALIZADO! Llama al nuevo filtro
        List<SensorData> dailyData = filterDataForMostRecentDay(sensorDataList);
        Log.d(TAG, "Actualizando UI con " + dailyData.size() + " registros del día más reciente.");

        if (dailyData.isEmpty() || getContext() == null || binding == null) {
            clearUI();
            return;
        }

        // 2. DATO ACTUAL (El último de la lista DIARIA)
        SensorData lastData = dailyData.get(dailyData.size() - 1);
        float currentPM25 = lastData.getPm25();
        float currentPM10 = lastData.getPm10();

        currentPmValue = String.format(Locale.US, "%.1f µg/m³", currentPM25);
        binding.tvPm25Current.setText(currentPmValue);
        binding.tvPm10Current.setText(String.format(Locale.US, "%.1f µg/m³", currentPM10));

        String recommendation = RecommendationEngine.getPMRecommendation(currentPM25);
        binding.tvPmRecommendation.setText(recommendation);

        if (currentPM25 < 12) {
            binding.tvPmStatus.setText("Calidad del aire buena");
            currentPmStatus = "BUENO";
        } else if (currentPM25 < 35.4) {
            binding.tvPmStatus.setText("Calidad moderada");
            currentPmStatus = "MODERADO";
        } else {
            binding.tvPmStatus.setText("Calidad dañina");
            currentPmStatus = "MALO";
        }

        // 3. ESTADÍSTICAS (Promedio, Max, Min del día más reciente)
        float sum_pm25 = 0, max_pm25 = Float.NEGATIVE_INFINITY, min_pm25 = Float.POSITIVE_INFINITY;
        float sum_pm10 = 0, max_pm10 = Float.NEGATIVE_INFINITY, min_pm10 = Float.POSITIVE_INFINITY;
        int validPm25Count = 0;
        int validPm10Count = 0;

        for (SensorData data : dailyData) { // Usar la lista DIARIA
            float pm25 = data.getPm25();
            if (!Float.isNaN(pm25)) {
                sum_pm25 += pm25;
                max_pm25 = Math.max(max_pm25, pm25);
                min_pm25 = Math.min(min_pm25, pm25);
                validPm25Count++;
            }
            float pm10 = data.getPm10();
            if (!Float.isNaN(pm10)) {
                sum_pm10 += pm10;
                max_pm10 = Math.max(max_pm10, pm10);
                min_pm10 = Math.min(min_pm10, pm10);
                validPm10Count++;
            }
        }

        // 4. Mostrar estadísticas DIARIAS
        if (validPm25Count > 0) {
            float avg_pm25 = sum_pm25 / validPm25Count;
            binding.tvPm25Avg.setText(String.format(Locale.US, "%.1f µg/m³", avg_pm25));
            binding.tvPm25Max.setText(String.format(Locale.US, "%.1f µg/m³", max_pm25));
            binding.tvPm25Min.setText(String.format(Locale.US, "%.1f µg/m³", min_pm25));
        } else {
            binding.tvPm25Avg.setText("-- µg/m³");
            binding.tvPm25Max.setText("-- µg/m³");
            binding.tvPm25Min.setText("-- µg/m³");
        }
        if (validPm10Count > 0) {
            float avg_pm10 = sum_pm10 / validPm10Count;
            binding.tvPm10Avg.setText(String.format(Locale.US, "%.1f µg/m³", avg_pm10));
            binding.tvPm10Max.setText(String.format(Locale.US, "%.1f µg/m³", max_pm10));
            binding.tvPm10Min.setText(String.format(Locale.US, "%.1f µg/m³", min_pm10));
        } else {
            binding.tvPm10Avg.setText("-- µg/m³");
            binding.tvPm10Max.setText("-- µg/m³");
            binding.tvPm10Min.setText("-- µg/m³");
        }
    }

    private void setupCharts() {
        setupLineChart(binding.chartPmLine);
        setupPieChart(binding.chartPmPie);
    }

    private void setupLineChart(LineChart chart) {
        chart.getDescription().setEnabled(false);
        chart.setDrawGridBackground(false);
        chart.setTouchEnabled(true);
        chart.setDragEnabled(true);
        chart.setScaleEnabled(true);
        chart.setPinchZoom(true);
        chart.setNoDataText("Cargando datos...");
        XAxis xAxis = chart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setDrawLabels(false);
    }

    private void setupPieChart(PieChart chart) {
        chart.getDescription().setEnabled(false);
        chart.setDrawHoleEnabled(true);
        chart.setHoleColor(Color.WHITE);
        chart.setTransparentCircleRadius(61f);
        chart.setDrawCenterText(true);
        chart.setCenterText("Calidad\ndel Aire");
        chart.setNoDataText("Cargando datos...");
    }

    private void updateCharts() {
        if (sensorDataList == null || sensorDataList.isEmpty() || binding == null) {
            clearUI();
            return;
        }
        updateLineChart(sensorDataList);

        // ¡ACTUALIZADO! Gráfico de Pastel usa la lista DIARIA (día más reciente)
        List<SensorData> dailyData = filterDataForMostRecentDay(sensorDataList);
        updatePieChart(dailyData);
    }

    private void updateLineChart(List<SensorData> dataList) {
        if (getContext() == null || binding == null) return;
        ArrayList<Entry> entriesPM25 = new ArrayList<>();
        ArrayList<Entry> entriesPM10 = new ArrayList<>();
        for (int i = 0; i < dataList.size(); i++) {
            float pm25 = dataList.get(i).getPm25();
            if (!Float.isNaN(pm25)) {
                entriesPM25.add(new Entry(i, pm25));
            }
            float pm10 = dataList.get(i).getPm10();
            if (!Float.isNaN(pm10)) {
                entriesPM10.add(new Entry(i, pm10));
            }
        }
        LineDataSet dataSetPM25 = new LineDataSet(entriesPM25, "PM2.5 (Histórico)");
        dataSetPM25.setColor(ContextCompat.getColor(getContext(), R.color.colorPrimaryDark));
        dataSetPM25.setLineWidth(2.5f);
        dataSetPM25.setCircleColor(ContextCompat.getColor(getContext(), R.color.colorPrimaryDark));
        dataSetPM25.setCircleRadius(3f);
        dataSetPM25.setDrawCircleHole(false);
        dataSetPM25.setValueTextSize(10f);
        dataSetPM25.setDrawFilled(true);
        dataSetPM25.setFillColor(ContextCompat.getColor(getContext(), R.color.colorPrimaryDark));
        dataSetPM25.setFillAlpha(50);
        dataSetPM25.setDrawValues(false);
        LineDataSet dataSetPM10 = new LineDataSet(entriesPM10, "PM10 (Histórico)");
        dataSetPM10.setColor(ContextCompat.getColor(getContext(), R.color.colorAccent));
        dataSetPM10.setLineWidth(2.5f);
        dataSetPM10.setCircleColor(ContextCompat.getColor(getContext(), R.color.colorAccent));
        dataSetPM10.setCircleRadius(3f);
        dataSetPM10.setDrawCircleHole(false);
        dataSetPM10.setValueTextSize(10f);
        dataSetPM10.setDrawValues(false);
        LineData lineData = new LineData();
        if (!entriesPM25.isEmpty()) lineData.addDataSet(dataSetPM25);
        if (!entriesPM10.isEmpty()) lineData.addDataSet(dataSetPM10);
        if (lineData.getDataSetCount() == 0) {
            binding.chartPmLine.clear();
            binding.chartPmLine.setNoDataText("Sin datos de PM para el gráfico.");
            binding.chartPmLine.invalidate();
            return;
        }
        binding.chartPmLine.setData(lineData);
        binding.chartPmLine.animateX(1000);
        binding.chartPmLine.invalidate();
    }

    private void updatePieChart(List<SensorData> dataList) {
        if (getContext() == null || binding == null) return;
        int good = 0, moderate = 0, unhealthy = 0, veryUnhealthy = 0;
        for (SensorData data : dataList) { // Usar dataList (lista diaria)
            float pm25 = data.getPm25();
            if (Float.isNaN(pm25)) continue;
            if (pm25 < 12) good++;
            else if (pm25 < 35.4) moderate++;
            else if (pm25 < 55.4) unhealthy++;
            else veryUnhealthy++;
        }
        ArrayList<PieEntry> entries = new ArrayList<>();
        if (good > 0) entries.add(new PieEntry(good, "Bueno"));
        if (moderate > 0) entries.add(new PieEntry(moderate, "Moderado"));
        if (unhealthy > 0) entries.add(new PieEntry(unhealthy, "Dañino"));
        if (veryUnhealthy > 0) entries.add(new PieEntry(veryUnhealthy, "Muy Dañino"));
        if (entries.isEmpty()) {
            binding.chartPmPie.clear();
            binding.chartPmPie.setNoDataText("Sin datos del último día.");
            binding.chartPmPie.setCenterText("Calidad\n(Últ. Día)");
            binding.chartPmPie.invalidate();
            return;
        }
        PieDataSet dataSet = new PieDataSet(entries, "Calidad del Aire (Últ. Día)");
        dataSet.setColors(
                ContextCompat.getColor(getContext(), R.color.status_good),
                ContextCompat.getColor(getContext(), R.color.status_moderate),
                ContextCompat.getColor(getContext(), R.color.status_bad),
                Color.rgb(244, 67, 54)
        );
        dataSet.setValueTextSize(12f);
        dataSet.setValueTextColor(Color.WHITE);
        PieData pieData = new PieData(dataSet);
        binding.chartPmPie.setData(pieData);
        binding.chartPmPie.setCenterText("Calidad\n(Últ. Día)");
        binding.chartPmPie.animateY(1000);
        binding.chartPmPie.invalidate();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
package com.jnm.apptesis.view.fragments;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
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
import com.jnm.apptesis.databinding.FragmentTempHBinding;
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

public class TempH extends Fragment {

    private FragmentTempHBinding binding;
    private List<SensorData> sensorDataList;
    private SheetDataLoader dataLoader;
    private int colorPrimary, colorAccent;
    private String currentTempStatus = "SIN DATOS";
    private String currentHumidityStatus = "SIN DATOS";
    private String currentTempValue = "-- °C";
    private String currentHumidityValue = "-- %";

    private static final DateTimeFormatter TIMESTAMP_FORMATTER = DateTimeFormatter.ofPattern("d/M/yyyy H:mm:ss");
    private static final String TAG = "TempHFragment";

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getContext() != null) {
            dataLoader = new SheetDataLoader();
            colorPrimary = ContextCompat.getColor(requireContext(), R.color.colorPrimary);
            colorAccent = ContextCompat.getColor(requireContext(), R.color.colorAccent);
            Utils.init(getContext());
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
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
        sensorDataList = DataRepository.getInstance().getSensorData();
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
        if (binding != null) binding.swipeRefreshLayoutTempH.setRefreshing(true);
        dataLoader.fetchLatestData(new SheetDataLoader.DataLoadCallback() {
            @Override
            public void onSuccess(ArrayList<SensorData> data) {
                if (binding == null || getContext() == null) return;
                DataRepository.getInstance().setSensorData(data);
                sensorDataList = data;
                updateUI();
                updateLineChartHistorical();
                updateBarChart();
                binding.swipeRefreshLayoutTempH.setRefreshing(false);
                showToast("Datos actualizados");
            }
            @Override
            public void onError(String error) {
                if (binding == null || getContext() == null) return;
                showToast("Error: " + error);
                binding.swipeRefreshLayoutTempH.setRefreshing(false);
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
        binding.tvTempCurrent.setText("-- °C");
        binding.tvHumidityCurrent.setText("-- %");
        binding.tvTempHStatus.setText("Sin datos");
        binding.tvTempAvg.setText("--"); binding.tvTempMax.setText("--"); binding.tvTempMin.setText("--");
        binding.tvHumidityAvg.setText("--"); binding.tvHumidityMax.setText("--"); binding.tvHumidityMin.setText("--");
        currentTempStatus = "SIN DATOS";
        currentHumidityStatus = "SIN DATOS";
        binding.chartTempHLine.clear();
        binding.chartTempHBar.clear();
    }

    private void showToast(String message) {
        if (isAdded() && getContext() != null) {
            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
        }
    }

    // --- ESTADÍSTICAS CORREGIDAS (PROBLEMA 2) ---
    private void updateUI() {
        List<SensorData> dailyData = filterDataForMostRecentDay(sensorDataList);
        if (dailyData.isEmpty() || getContext() == null || binding == null) {
            clearUI();
            return;
        }

        SensorData lastData = dailyData.get(dailyData.size() - 1);
        float currentTemp = lastData.getTemperature();
        float currentHumidity = lastData.getHumidity();

        // --- Tarjeta de Estado Actual ---
        if (isValidFloat(currentTemp)) {
            currentTempValue = String.format(Locale.US, "%.1f °C", currentTemp);
            binding.tvTempCurrent.setText(currentTempValue);
            if (currentTemp > 25) { currentTempStatus = "MALO"; binding.tvTempHStatus.setText("Temperatura alta"); }
            else if (currentTemp < 18) { currentTempStatus = "MALO"; binding.tvTempHStatus.setText("Temperatura baja"); }
            else { currentTempStatus = "BUENO"; binding.tvTempHStatus.setText("Condiciones confortables"); }
            binding.tvTempRecommendation.setText(RecommendationEngine.getTempRecommendation(currentTemp));
        } else {
            currentTempValue = "-- °C"; currentTempStatus = "SIN DATOS";
            binding.tvTempCurrent.setText(currentTempValue);
            binding.tvTempRecommendation.setText("Datos insuficientes.");
            binding.tvTempHStatus.setText("Sin datos");
        }

        if (isValidFloat(currentHumidity)) {
            currentHumidityValue = String.format(Locale.US, "%.1f %%", currentHumidity);
            binding.tvHumidityCurrent.setText(currentHumidityValue);
            currentHumidityStatus = (currentHumidity > 70 || currentHumidity < 30) ? "MALO" : "BUENO";
            binding.tvHumidityRecommendation.setText(RecommendationEngine.getHumidityRecommendation(currentHumidity));
        } else {
            currentHumidityValue = "-- %"; currentHumidityStatus = "SIN DATOS";
            binding.tvHumidityCurrent.setText(currentHumidityValue);
            binding.tvHumidityRecommendation.setText("Datos insuficientes.");
        }

        // --- Tarjeta de Estadísticas (CON MAX/MIN AHORA) ---
        float tempSum = 0, tempMax = Float.NEGATIVE_INFINITY, tempMin = Float.POSITIVE_INFINITY;
        float humiditySum = 0, humidityMax = Float.NEGATIVE_INFINITY, humidityMin = Float.POSITIVE_INFINITY;
        int tempCount = 0, humidityCount = 0;

        for (SensorData data : dailyData) {
            float temp = data.getTemperature();
            if (isValidFloat(temp)) { tempSum += temp; tempMax = Math.max(tempMax, temp); tempMin = Math.min(tempMin, temp); tempCount++; }
            float humidity = data.getHumidity();
            if (isValidFloat(humidity)) { humiditySum += humidity; humidityMax = Math.max(humidityMax, humidity); humidityMin = Math.min(humidityMin, humidity); humidityCount++; }
        }

        // Mostrar estadísticas de Temperatura
        if (tempCount > 0) {
            binding.tvTempAvg.setText(String.format(Locale.US, "%.1f °C", (tempSum / tempCount)));
            binding.tvTempMax.setText(String.format(Locale.US, "%.1f °C", tempMax));
            binding.tvTempMin.setText(String.format(Locale.US, "%.1f °C", tempMin));
        }
        // Mostrar estadísticas de Humedad
        if (humidityCount > 0) {
            binding.tvHumidityAvg.setText(String.format(Locale.US, "%.1f %%", (humiditySum / humidityCount)));
            binding.tvHumidityMax.setText(String.format(Locale.US, "%.1f %%", humidityMax));
            binding.tvHumidityMin.setText(String.format(Locale.US, "%.1f %%", humidityMin));
        }
    }

    private boolean isValidFloat(float value) {
        return !Float.isNaN(value) && !Float.isInfinite(value);
    }

    private void setupLineChartHistorical() {
        LineChart chart = binding.chartTempHLine;
        chart.getDescription().setEnabled(false);
        chart.setNoDataText("Cargando datos históricos...");
        XAxis xAxis = chart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawLabels(false);
    }

    // --- EJE X CORREGIDO (PROBLEMA 3) ---
    private void setupBarChart() {
        BarChart chart = binding.chartTempHBar;
        chart.getDescription().setEnabled(false);
        chart.setNoDataText("Calculando promedios...");

        XAxis xAxis = chart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM); // <-- Eje X abajo
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);

        chart.getAxisLeft().setAxisMinimum(0f);
        chart.getAxisRight().setEnabled(false);
    }

    // --- GRÁFICO DE LÍNEA CORREGIDO (PROBLEMA 5) ---
    private void updateLineChartHistorical() {
        if (binding == null || sensorDataList.isEmpty() || getContext() == null) {
            if (binding != null) binding.chartTempHLine.clear();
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
        tempDataSet.setDrawCircles(false);
        tempDataSet.setDrawValues(false);
        tempDataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);
        tempDataSet.setDrawFilled(true);
        tempDataSet.setFillDrawable(ContextCompat.getDrawable(getContext(), R.drawable.fade_red));
        tempDataSet.setFillAlpha(50);

        LineDataSet humidityDataSet = new LineDataSet(humidityEntries, "Humedad (%)");
        humidityDataSet.setColor(Color.BLUE);
        humidityDataSet.setDrawCircles(false);
        humidityDataSet.setDrawValues(false);
        humidityDataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);
        humidityDataSet.setDrawFilled(true);
        humidityDataSet.setFillDrawable(ContextCompat.getDrawable(getContext(), R.drawable.fade_blue));
        humidityDataSet.setFillAlpha(50);

        LineData lineData = new LineData();
        if (!tempEntries.isEmpty()) lineData.addDataSet(tempDataSet);
        if (!humidityEntries.isEmpty()) lineData.addDataSet(humidityDataSet);

        binding.chartTempHLine.setData(lineData);
        binding.chartTempHLine.invalidate();
    }

    private void updateBarChart() {
        List<SensorData> dailyData = filterDataForMostRecentDay(sensorDataList);
        if (dailyData.isEmpty() || binding == null) return;

        Map<Integer, List<Float>> tempsByHour = new HashMap<>();
        for (SensorData data : dailyData) {
            try {
                LocalDateTime dt = LocalDateTime.parse(data.getTimestamp(), TIMESTAMP_FORMATTER);
                if (isValidFloat(data.getTemperature())) {
                    tempsByHour.computeIfAbsent(dt.getHour(), k -> new ArrayList<>()).add(data.getTemperature());
                }
            } catch (Exception e) {}
        }

        ArrayList<BarEntry> entries = new ArrayList<>();
        List<Integer> hours = tempsByHour.keySet().stream().sorted().collect(Collectors.toList());
        ArrayList<String> labels = new ArrayList<>();

        for (int i = 0; i < hours.size(); i++) {
            int h = hours.get(i);
            List<Float> vals = tempsByHour.get(h);
            float sum = 0; for(float f : vals) sum+=f;
            entries.add(new BarEntry(i, sum/vals.size()));
            labels.add(String.format("%02d:00", h));
        }

        if (!entries.isEmpty()) {
            binding.chartTempHBar.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));
            BarDataSet set = new BarDataSet(entries, "Temp Promedio (Últ. Día)");
            set.setColor(colorPrimary);
            set.setDrawValues(false);
            binding.chartTempHBar.setData(new BarData(set));
            binding.chartTempHBar.invalidate();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
package com.jnm.apptesis.view.fragments;

import android.content.Intent;
import android.graphics.Color; // Importar Color si se usa para gráficos
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log; // Importar Log si lo usas
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout; // Importar SwipeRefreshLayout si no estaba

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter; // Para BarChart
import com.github.mikephil.charting.formatter.ValueFormatter; // Para formatear valores
import com.github.mikephil.charting.utils.Utils; // Si usas degradados
import com.jnm.apptesis.R;
import com.jnm.apptesis.controller.ExcelReader;
import com.jnm.apptesis.controller.GoogleDriveManager;
import com.jnm.apptesis.controller.RecommendationEngine;
import com.jnm.apptesis.databinding.FragmentCoBinding;
import com.jnm.apptesis.model.SensorData;
import com.jnm.apptesis.view.RecommendationDetailActivity;

import java.time.LocalDateTime; // Necesario para BarChart por hora
import java.time.format.DateTimeFormatter; // Necesario para BarChart por hora
import java.time.format.DateTimeParseException; // Necesario para BarChart por hora
import java.util.ArrayList;
import java.util.HashMap; // Necesario para BarChart por hora
import java.util.List;
import java.util.Locale;
import java.util.Map; // Necesario para BarChart por hora
import java.util.stream.Collectors; // Necesario para BarChart por hora

public class Co extends Fragment {

    private FragmentCoBinding binding;
    private List<SensorData> sensorDataList;
    private GoogleDriveManager driveManager;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private int colorPrimary; // Para colores de gráficos
    private static final String TAG = "CoFragment"; // Para logs

    // Formato del timestamp del Excel. ¡Asegúrate que coincida!
    private static final DateTimeFormatter TIMESTAMP_FORMATTER = DateTimeFormatter.ofPattern("MM/dd/yyyy HH:mm");

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getContext() != null) {
            driveManager = new GoogleDriveManager(requireContext());
            colorPrimary = ContextCompat.getColor(getContext(), R.color.colorPrimary); // Obtener color primario
            // Inicializar Utils si usas degradados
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
        setupSwipeToRefresh(); // Renombrado de tu versión
        setupClickListeners();
        setupCharts();
        loadData(); // Carga inicial de datos
    }

    private void setupSwipeToRefresh() {
        if (getContext() != null && binding != null) { // Añadir check de binding
            // Usar colorPrimary como color base para la animación
            binding.swipeRefreshLayout.setColorSchemeColors(colorPrimary);
            binding.swipeRefreshLayout.setOnRefreshListener(this::loadData);
        }
    }

    private void setupClickListeners() {
        // Tu lógica de click listeners no necesita cambios para el color
        binding.cardRecommendation.setOnClickListener(v -> {
            if (sensorDataList != null && !sensorDataList.isEmpty()) {
                SensorData lastData = sensorDataList.get(sensorDataList.size() - 1);
                float currentCO2 = lastData.getCo2();

                // Crear Intent para abrir la actividad de detalle
                Intent intent = new Intent(getActivity(), RecommendationDetailActivity.class);

                // --- CORRECCIÓN AQUÍ ---
                // Pasamos el TIPO de parámetro (CO2) y el VALOR numérico actual
                intent.putExtra(RecommendationDetailActivity.EXTRA_PARAM_TYPE, RecommendationDetailActivity.TYPE_CO2);
                intent.putExtra(RecommendationDetailActivity.EXTRA_VALUE, currentCO2);
                // --- FIN CORRECCIÓN ---

                // Ya no es necesario pasar 'level' o 'pollutant_type'/'status_text'
                // porque la nueva Activity los determinará a partir del VALOR.

                startActivity(intent); // Iniciar la actividad
            } else {
                showToast("Carga los datos para ver recomendaciones.");
            }
        });
    }

    private void loadData() {
        showToast("Actualizando datos...");
        if (binding != null) {
            binding.swipeRefreshLayout.setRefreshing(true);
        } else {
            return; // Salir si binding es null
        }


        driveManager.downloadLatestExcel(new GoogleDriveManager.DownloadCallback() {
            @Override
            public void onSuccess(byte[] fileData) {
                mainHandler.post(() -> {
                    if (binding == null) return; // Comprobar binding de nuevo
                    sensorDataList = ExcelReader.readExcelFromBytes(fileData);
                    if (sensorDataList == null || sensorDataList.isEmpty()) {
                        showToast("No se encontraron datos.");
                        clearUI(); // Limpiar UI si no hay datos
                    } else {
                        Log.d(TAG, "Datos CO2 cargados: " + sensorDataList.size());
                        updateUI(); // Actualizar UI (que ahora llama a updateStatistics)
                        updateCharts(); // Actualizar gráficos
                        showToast("Datos actualizados."); // Quitado el emoji ✅
                    }
                    binding.swipeRefreshLayout.setRefreshing(false);
                });
            }

            @Override
            public void onError(String error) {
                mainHandler.post(() -> {
                    if (binding == null) return;
                    Log.e(TAG, "Error descarga CO2: " + error);
                    showToast("Error al descargar datos");
                    binding.swipeRefreshLayout.setRefreshing(false);
                    clearUI(); // Limpiar UI en caso de error
                });
            }
        });
    }

    // Método para limpiar la UI y los gráficos
    private void clearUI() {
        binding.tvCo2Current.setText("-- ppm");
        binding.tvCo2Status.setText("Sin datos");
        binding.tvCo2Avg.setText("-- ppm");
        binding.tvCo2Max.setText("-- ppm");
        binding.tvCo2Min.setText("-- ppm");
        binding.tvCo2Recommendation.setText("No hay datos disponibles.");
        if (binding != null) {
            binding.chartCo2Line.clear();
            binding.chartCo2Line.setNoDataText("Esperando datos...");
            binding.chartCo2Line.invalidate();
            binding.chartCo2Bar.clear();
            binding.chartCo2Bar.setNoDataText("Esperando datos...");
            binding.chartCo2Bar.invalidate();
            // Asegurar que el fondo vuelva al color primario
            binding.headerCo2Background.setBackgroundColor(colorPrimary);
        }
    }


    private void updateUI() {
        // Comprobaciones iniciales
        if (sensorDataList == null || sensorDataList.isEmpty() || getContext() == null || binding == null) {
            clearUI(); // Limpiar si no hay datos o contexto
            return;
        }

        SensorData lastData = sensorDataList.get(sensorDataList.size() - 1);
        float currentCO2 = lastData.getCo2();

        // Actualizar valor actual y recomendación
        binding.tvCo2Current.setText(isValidFloat(currentCO2) ? String.format(Locale.getDefault(), "%.0f ppm", currentCO2) : "-- ppm");
        binding.tvCo2Recommendation.setText(isValidFloat(currentCO2) ? RecommendationEngine.getCO2Recommendation(currentCO2) : "Datos insuficientes.");

        // Actualizar texto de estado (sin cambiar color de fondo)
        if (isValidFloat(currentCO2)) {
            String level = RecommendationEngine.getCO2Level(currentCO2); // Obtener nivel ("high", "medium", "low")
            String statusText;
            switch (level) {
                case "high": statusText = "Malo"; break;
                case "medium": statusText = "Moderado"; break;
                default: statusText = "Bueno"; break; // Asumir "low" o desconocido como Bueno
            }
            binding.tvCo2Status.setText(statusText);
        } else {
            binding.tvCo2Status.setText("Sin datos");
        }


        // --- CÓDIGO ELIMINADO PARA CAMBIAR COLOR DE FONDO ---
        // La siguiente sección que usaba ContextCompat.getColor y setBackgroundColor se ha quitado.
        // El color ahora se define directamente en fragment_co.xml (como @color/colorPrimary)
        // y no se modifica aquí.
        // --- FIN CÓDIGO ELIMINADO ---


        // Calcular y mostrar estadísticas
        updateStatistics(); // Llamar al método separado para estadísticas
    }

    // Método separado para calcular y mostrar estadísticas
    private void updateStatistics() {
        if (sensorDataList == null || sensorDataList.isEmpty() || binding == null) {
            binding.tvCo2Avg.setText("-- ppm");
            binding.tvCo2Max.setText("-- ppm");
            binding.tvCo2Min.setText("-- ppm");
            return;
        }

        float sum = 0, max = Float.NEGATIVE_INFINITY, min = Float.POSITIVE_INFINITY;
        int count = 0;
        for (SensorData data : sensorDataList) {
            float co2 = data.getCo2();
            // Asegurarse de incluir solo valores válidos en las estadísticas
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
            // Mostrar "--" si no hubo datos válidos para calcular
            binding.tvCo2Avg.setText("-- ppm");
            binding.tvCo2Max.setText("-- ppm");
            binding.tvCo2Min.setText("-- ppm");
        }
    }

    // Helper para verificar floats
    private boolean isValidFloat(float value) {
        return !Float.isNaN(value) && !Float.isInfinite(value);
    }


    private void setupCharts() {
        // Line Chart
        LineChart lineChart = binding.chartCo2Line;
        lineChart.getDescription().setEnabled(false);
        lineChart.setDrawGridBackground(false); // Fondo blanco
        lineChart.setTouchEnabled(true);
        lineChart.setDragEnabled(true);
        lineChart.setScaleEnabled(true);
        lineChart.setPinchZoom(true);
        lineChart.setNoDataText("Cargando..."); // Texto inicial
        XAxis xAxisLine = lineChart.getXAxis();
        xAxisLine.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxisLine.setDrawGridLines(false);
        xAxisLine.setDrawLabels(false); // No mostrar etiquetas numéricas en eje X

        // Bar Chart
        BarChart barChart = binding.chartCo2Bar;
        barChart.getDescription().setEnabled(false);
        barChart.setDrawGridBackground(false);
        barChart.setFitBars(true); // Ajustar ancho barras
        barChart.setNoDataText("Cargando...");
        barChart.setTouchEnabled(true);
        barChart.setDragEnabled(true);
        barChart.setScaleEnabled(true);
        XAxis xAxisBar = barChart.getXAxis();
        xAxisBar.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxisBar.setDrawGridLines(false);
        xAxisBar.setGranularity(1f); // Una etiqueta por barra
        xAxisBar.setDrawLabels(true); // Mostrar etiquetas (horas)

        barChart.getAxisLeft().setAxisMinimum(0f); // Empezar Y en 0
        barChart.getAxisRight().setEnabled(false); // Ocultar eje Y derecho
    }

    private void updateCharts() {
        if (sensorDataList == null || sensorDataList.isEmpty() || binding == null) {
            clearCharts(); // Llamar a método para limpiar gráficos
            return;
        }
        updateLineChart();
        updateBarChart(); // Usar la versión con agrupación por hora
    }

    // Método para limpiar los gráficos explícitamente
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


    private void updateLineChart() {
        // Comprobaciones iniciales
        if (getContext() == null || binding == null || sensorDataList == null || sensorDataList.isEmpty()) {
            clearCharts();
            return;
        }

        ArrayList<Entry> entries = new ArrayList<>();
        for (int i = 0; i < sensorDataList.size(); i++) {
            float co2 = sensorDataList.get(i).getCo2();
            if (isValidFloat(co2)) { // Solo añadir entradas válidas
                entries.add(new Entry(i, co2));
            }
        }

        // Si no hay entradas válidas, limpiar y salir
        if (entries.isEmpty()) {
            clearCharts();
            binding.chartCo2Line.setNoDataText("No hay datos de CO2 válidos.");
            binding.chartCo2Line.invalidate();
            return;
        }


        LineDataSet dataSet = new LineDataSet(entries, "Nivel de CO₂ (ppm)");
        dataSet.setColor(colorPrimary); // Usar color primario (celeste)
        dataSet.setLineWidth(2f);
        dataSet.setCircleColor(colorPrimary); // Círculos del mismo color
        dataSet.setCircleRadius(2f);
        dataSet.setDrawCircleHole(false);

        // Mostrar valores en el gráfico
        dataSet.setDrawValues(true);
        dataSet.setValueTextColor(Color.BLACK); // Color negro para visibilidad
        dataSet.setValueTextSize(9f);
        // Formatear valor sin decimales
        dataSet.setValueFormatter(new ValueFormatter() {
            @Override
            public String getPointLabel(Entry entry) {
                return String.format(Locale.US, "%.0f", entry.getY());
            }
        });

        // Estilo con relleno y curvas
        dataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);
        dataSet.setDrawFilled(true);
        // Usar color sólido semitransparente como relleno (degradado opcional)
        dataSet.setFillColor(colorPrimary);
        dataSet.setFillAlpha(60); // Ajusta la transparencia


        LineData lineData = new LineData(dataSet);
        binding.chartCo2Line.setData(lineData);
        binding.chartCo2Line.animateX(500); // Animación más corta
        binding.chartCo2Line.invalidate();
    }


    // Versión de updateBarChart CON AGRUPACIÓN POR HORA
    private void updateBarChart() {
        if (getContext() == null || binding == null || sensorDataList == null || sensorDataList.isEmpty()) {
            clearCharts();
            return;
        }

        Map<Integer, List<Float>> co2ByHour = new HashMap<>();
        int parseErrors = 0;
        Log.d(TAG, "Calculando promedios CO2 por hora para BarChart...");

        // Agrupar valores de CO2 por hora
        for (SensorData data : sensorDataList) {
            try {
                String timestampString = data.getTimestamp();
                if (timestampString != null && !timestampString.isEmpty()) {
                    LocalDateTime timestamp = LocalDateTime.parse(timestampString, TIMESTAMP_FORMATTER);
                    int hour = timestamp.getHour();
                    if (isValidFloat(data.getCo2())) { // Usar CO2 aquí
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

        // Calcular promedios y preparar entradas
        for (int i = 0; i < sortedHours.size(); i++) {
            int hour = sortedHours.get(i);
            List<Float> co2Values = co2ByHour.get(hour); // Obtener valores de CO2
            float avgCo2 = Float.NaN; int count = 0;

            if (co2Values != null && !co2Values.isEmpty()) {
                float sum = 0;
                for(float co2 : co2Values) { if (isValidFloat(co2)) { sum += co2; count++; } }
                if (count > 0) avgCo2 = sum / count;
            }

            if (isValidFloat(avgCo2)) {
                barEntries.add(new BarEntry(i, avgCo2));
                xAxisLabels.add(String.format("%02d:00", hour));
                Log.v(TAG, String.format("Hora CO2 %02d: Prom=%.0f ppm", hour, avgCo2));
            } else { Log.w(TAG, "Sin datos válidos CO2 hora " + hour); }
        }

        XAxis xAxis = binding.chartCo2Bar.getXAxis();
        if (!xAxisLabels.isEmpty()) {
            xAxis.setValueFormatter(new IndexAxisValueFormatter(xAxisLabels));
            xAxis.setLabelCount(Math.min(xAxisLabels.size(), 12));
            xAxis.setGranularity(1f); xAxis.setGranularityEnabled(true);
            if (xAxisLabels.size() > 8) { xAxis.setLabelRotationAngle(-45); } else { xAxis.setLabelRotationAngle(0); }
            // Ajustar límites del eje X
            xAxis.setAxisMinimum(-0.5f);
            xAxis.setAxisMaximum(barEntries.size() - 0.5f);
        } else {
            Log.w(TAG, "No se generaron etiquetas para BarChart CO2.");
            xAxis.setValueFormatter(null); xAxis.setLabelCount(0);
            xAxis.setAxisMinimum(0f); xAxis.setAxisMaximum(0f);
        }

        if (barEntries.isEmpty()) {
            Log.w(TAG, "BarChart CO2 sin entradas válidas.");
            binding.chartCo2Bar.clear();
            binding.chartCo2Bar.setNoDataText("No hay datos de promedios por periodo.");
            binding.chartCo2Bar.invalidate();
            return;
        }

        BarDataSet barDataSet = new BarDataSet(barEntries, "CO₂ promedio (ppm)");
        barDataSet.setColor(colorPrimary); // Usar color primario
        barDataSet.setValueTextColor(Color.BLACK); // Valores en negro
        barDataSet.setValueTextSize(10f);
        barDataSet.setDrawValues(true);
        barDataSet.setValueFormatter(new ValueFormatter() {
            @Override
            public String getBarLabel(BarEntry barEntry) {
                return isValidFloat(barEntry.getY()) ? String.format(Locale.US, "%.0f", barEntry.getY()) : ""; // Sin decimales
            }
        });

        BarData barData = new BarData(barDataSet);
        barData.setBarWidth(0.7f); // Ancho de barras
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
        binding = null; // Liberar binding
    }
}
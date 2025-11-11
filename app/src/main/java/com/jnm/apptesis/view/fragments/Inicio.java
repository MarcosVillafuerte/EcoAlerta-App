package com.jnm.apptesis.view.fragments;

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

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.MarkerOptions;
import com.jnm.apptesis.R;
import com.jnm.apptesis.controller.ExcelReader;
import com.jnm.apptesis.controller.GoogleDriveManager;
import com.jnm.apptesis.databinding.FragmentInicioBinding;
import com.jnm.apptesis.model.SensorData;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class Inicio extends Fragment implements OnMapReadyCallback {

    private FragmentInicioBinding binding;
    private GoogleMap googleMap;
    private Handler autoUpdateHandler = new Handler(Looper.getMainLooper());
    private Runnable autoUpdateRunnable;

    // 1. AÑADIR LISTA DE DATOS Y MANAGERS
    private ArrayList<SensorData> sensorDataList;
    private GoogleDriveManager driveManager;
    private ExcelReader excelReader;
    private static final String TAG = "InicioFragment";


    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentInicioBinding.inflate(inflater, container, false);

        // 2. INICIALIZAR MANAGERS (para el Swipe-Refresh)
        if (getContext() != null) {
            driveManager = new GoogleDriveManager(requireContext());
            excelReader = new ExcelReader(requireContext());
        }

        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding.mapView.onCreate(savedInstanceState);
        binding.mapView.getMapAsync(this);

        // 3. OBTENER LA LISTA DE DATOS DE MAINACTIVITY
        if (getArguments() != null && getArguments().containsKey("fullSensorDataList")) {
            sensorDataList = (ArrayList<SensorData>) getArguments().getSerializable("fullSensorDataList");
            Log.d(TAG, "Datos recibidos: " + sensorDataList.size());
        } else {
            sensorDataList = new ArrayList<>();
            Log.e(TAG, "No se recibieron datos de MainActivity.");
        }

        setupSwipeToRefresh();

        // 4. MOSTRAR DATOS (en lugar de llamar a loadData())
        displayData();
        // El auto-refresh ahora llamará a loadData()
        startAutoUpdate();
    }

    // 5. NUEVO MÉTODO PARA MOSTRAR LOS DATOS RECIBIDOS
    private void displayData() {
        if (sensorDataList == null || sensorDataList.isEmpty()) {
            // Si la lista está vacía (ej. error de carga), mostramos "Sin datos"
            updateDashboard(Float.NaN, Float.NaN, Float.NaN, 0);
            if(binding != null) {
                binding.tvSummaryStatus.setText("No se pudieron cargar los datos.");
                binding.tvLastUpdated.setText("Actualizado: --:--:--");
            }
            return;
        }

        // ¡REQUISITO CUMPLIDO! Tomar la ÚLTIMA lectura
        SensorData latestData = sensorDataList.get(sensorDataList.size() - 1);

        // Actualizar el dashboard con datos reales
        updateDashboard(
                latestData.getCo2(),
                latestData.getPm25(),
                latestData.getTemperature(),
                (int) latestData.getHumidity()
        );

        // Actualizar el resumen
        if(binding != null) {
            binding.tvSummaryStatus.setText(getOverallStatus(latestData));
        }
    }

    // (Opcional) Helper para el texto de resumen
    private String getOverallStatus(SensorData data) {
        if (data == null) return "Sin datos.";

        if (data.getCo2() > 2000 || data.getPm25() > 35.4) {
            return "Revise los niveles, calidad de aire pobre.";
        }
        if (data.getCo2() > 1000 || data.getPm25() > 12) {
            return "El estado general del ambiente es moderado.";
        }
        return "El estado general del ambiente es bueno.";
    }


    /**
     * 6. "loadData()" AHORA ES SÓLO PARA EL SWIPE-REFRESH
     * (Y ahora sí carga datos de verdad)
     */
    private void loadData() {
        if (driveManager == null || excelReader == null) {
            if(binding != null) binding.swipeRefreshLayout.setRefreshing(false);
            return;
        }

        showToast("Actualizando datos...");
        if(binding != null) binding.swipeRefreshLayout.setRefreshing(true);

        driveManager.downloadLatestExcel(new GoogleDriveManager.DownloadCallback() {
            @Override
            public void onSuccess(byte[] fileData) {
                InputStream inputStream = new ByteArrayInputStream(fileData);
                excelReader.readExcelData(inputStream, new ExcelReader.ExcelReadCallback() {
                    @Override
                    public void onSuccess(List<SensorData> data) {
                        if (getContext() == null || binding == null) return; // Vista destruida

                        sensorDataList = new ArrayList<>(data); // Guardar nueva lista
                        displayData(); // Volver a mostrar los datos

                        binding.swipeRefreshLayout.setRefreshing(false);
                        showToast("Datos actualizados.");
                    }

                    @Override
                    public void onError(String error) {
                        if (getContext() == null || binding == null) return;
                        binding.swipeRefreshLayout.setRefreshing(false);
                        showToast("Error al leer: " + error);
                    }
                });
            }

            @Override
            public void onError(String error) {
                if (getContext() == null || binding == null) return;
                // Usar mainHandler (ya está en el hilo UI)
                binding.swipeRefreshLayout.setRefreshing(false);
                showToast("Error de descarga: " + error);
            }
        });
    }


    @Override
    public void onMapReady(@NonNull GoogleMap map) {
        googleMap = map;
        setupMap();
    }

    private void setupMap() {
        if (googleMap == null) return;

        LatLng sensor1 = new LatLng(-12.046374, -77.042793); // Lima, Perú (Ejemplo)
        LatLng sensor2 = new LatLng(-12.085312, -77.050352); // Lince, Lima (Ejemplo)
        LatLng sensor3 = new LatLng(-12.121404, -77.028244); // Miraflores, Lima (Ejemplo)

        googleMap.clear();
        googleMap.addMarker(new MarkerOptions().position(sensor1).title("Sensor A"));
        googleMap.addMarker(new MarkerOptions().position(sensor2).title("Sensor B"));
        googleMap.addMarker(new MarkerOptions().position(sensor3).title("Sensor C"));

        LatLngBounds.Builder builder = new LatLngBounds.Builder();
        builder.include(sensor1);
        builder.include(sensor2);
        builder.include(sensor3);
        LatLngBounds bounds = builder.build();
        googleMap.moveCamera(CameraUpdateFactory.newLatLngBounds(bounds, 100));
    }

    private void setupSwipeToRefresh() {
        if (binding == null || getContext() == null) return;
        binding.swipeRefreshLayout.setColorSchemeResources(R.color.colorPrimary, R.color.colorAccent);
        binding.swipeRefreshLayout.setOnRefreshListener(this::loadData);
    }

    /**
     * 7. MÉTODO "updateDashboard" MODIFICADO
     * para manejar valores inválidos (NaN)
     */
    public void updateDashboard(float co2, float pm25, float temp, int humidity) {
        if(binding == null) return; // Vista ya destruida

        // --- Actualizar Tarjeta de CO2 ---
        if (Float.isNaN(co2)) {
            binding.tvCo2Value.setText("-- ppm");
        } else {
            binding.tvCo2Value.setText(String.format(Locale.getDefault(), "%.0f ppm", co2));
        }

        // --- Actualizar Tarjeta de PM2.5 ---
        if (Float.isNaN(pm25)) {
            binding.tvPm25Value.setText("-- µg/m³");
        } else {
            binding.tvPm25Value.setText(String.format(Locale.getDefault(), "%.0f µg/m³", pm25));
        }

        // --- Actualizar Tarjeta de Temperatura ---
        if (Float.isNaN(temp)) {
            binding.tvTempValue.setText("-- °C");
        } else {
            binding.tvTempValue.setText(String.format(Locale.getDefault(), "%.1f °C", temp));
        }

        // --- Actualizar Tarjeta de Humedad ---
        if (humidity <= 0 && Float.isNaN(temp)) { // Asumir que <= 0 es inválido si temp también lo es
            binding.tvHumidityValue.setText("-- %");
        } else {
            binding.tvHumidityValue.setText(String.format(Locale.getDefault(), "%d %%", humidity));
        }

        // --- Actualizar la hora de la última actualización ---
        String currentTime = new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date());
        binding.tvLastUpdated.setText("Actualizado: " + currentTime);
    }


    // --- Lógica de Actualización Automática ---
    private void startAutoUpdate() {
        autoUpdateRunnable = () -> {
            loadData();
            autoUpdateHandler.postDelayed(autoUpdateRunnable, 5 * 60 * 1000); // 5 minutos
        };
        autoUpdateHandler.post(autoUpdateRunnable);
    }

    private void stopAutoUpdate() {
        if (autoUpdateRunnable != null) {
            autoUpdateHandler.removeCallbacks(autoUpdateRunnable);
        }
    }

    // --- Manejo del Ciclo de Vida para el Mapa y el Temporizador ---
    @Override
    public void onResume() {
        super.onResume();
        if(binding != null) binding.mapView.onResume();
        startAutoUpdate();
    }

    @Override
    public void onPause() {
        super.onPause();
        if(binding != null) binding.mapView.onPause();
        stopAutoUpdate();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if(binding != null) binding.mapView.onDestroy();
        binding = null;
    }

    @Override
    public void onLowMemory() {
        super.onLowMemory();
        if(binding != null) binding.mapView.onLowMemory();
    }

    private void showToast(String message) {
        if (getContext() != null) {
            Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
        }
    }
}
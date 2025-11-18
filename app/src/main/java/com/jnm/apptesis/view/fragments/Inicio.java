package com.jnm.apptesis.view.fragments;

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
import androidx.fragment.app.Fragment;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.MarkerOptions;
import com.jnm.apptesis.R;
import com.jnm.apptesis.controller.SheetDataLoader;
import com.jnm.apptesis.databinding.FragmentInicioBinding;
import com.jnm.apptesis.model.DataRepository;
import com.jnm.apptesis.model.SensorData;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public class Inicio extends Fragment implements OnMapReadyCallback {

    private FragmentInicioBinding binding;
    private GoogleMap googleMap;
    private Handler autoUpdateHandler = new Handler(Looper.getMainLooper());
    private Runnable autoUpdateRunnable;

    private ArrayList<SensorData> sensorDataList;
    private SheetDataLoader dataLoader; // Usamos el cargador rápido
    private static final String TAG = "InicioFragment";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentInicioBinding.inflate(inflater, container, false);
        dataLoader = new SheetDataLoader(); // Inicializar cargador rápido
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding.mapView.onCreate(savedInstanceState);
        binding.mapView.getMapAsync(this);

        // --- CAMBIO PRINCIPAL: Obtener datos del Repositorio (Memoria RAM) ---
        sensorDataList = DataRepository.getInstance().getSensorData();

        if (sensorDataList != null && !sensorDataList.isEmpty()) {
            Log.d(TAG, "Datos obtenidos del Repositorio: " + sensorDataList.size());
            displayData();
        } else {
            Log.w(TAG, "El repositorio está vacío. Intentando recargar...");
            loadData(); // Si está vacío, intentamos descargar
        }

        setupSwipeToRefresh();
        startAutoUpdate();
    }

    private void displayData() {
        if (sensorDataList == null || sensorDataList.isEmpty()) {
            updateDashboard(Float.NaN, Float.NaN, Float.NaN, 0);
            if(binding != null) {
                binding.tvSummaryStatus.setText("No hay datos disponibles.");
                binding.tvLastUpdated.setText("Actualizado: --:--:--");
            }
            return;
        }

        // Tomar la ÚLTIMA lectura
        SensorData latestData = sensorDataList.get(sensorDataList.size() - 1);

        updateDashboard(
                latestData.getCo2(),
                latestData.getPm25(),
                latestData.getTemperature(),
                (int) latestData.getHumidity()
        );

        if(binding != null) {
            binding.tvSummaryStatus.setText(getOverallStatus(latestData));
        }
    }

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

    // --- Carga Rápida (Swipe Refresh) ---
    private void loadData() {
        if (binding != null) binding.swipeRefreshLayout.setRefreshing(true);

        // Usamos SheetDataLoader (JSON Rápido) en vez de ExcelReader
        dataLoader.fetchLatestData(new SheetDataLoader.DataLoadCallback() {
            @Override
            public void onSuccess(ArrayList<SensorData> data) {
                if (getContext() == null || binding == null) return;

                // Actualizamos repositorio y lista local
                DataRepository.getInstance().setSensorData(data);
                sensorDataList = data;

                displayData();

                binding.swipeRefreshLayout.setRefreshing(false);
                showToast("Datos actualizados (Rápido)");
            }

            @Override
            public void onError(String error) {
                if (getContext() == null || binding == null) return;
                binding.swipeRefreshLayout.setRefreshing(false);
                showToast("Error: " + error);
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
        LatLng sensor1 = new LatLng(-12.046374, -77.042793);
        LatLng sensor2 = new LatLng(-12.085312, -77.050352);
        LatLng sensor3 = new LatLng(-12.121404, -77.028244);

        googleMap.clear();
        googleMap.addMarker(new MarkerOptions().position(sensor1).title("Sensor A"));
        googleMap.addMarker(new MarkerOptions().position(sensor2).title("Sensor B"));
        googleMap.addMarker(new MarkerOptions().position(sensor3).title("Sensor C"));

        LatLngBounds.Builder builder = new LatLngBounds.Builder();
        builder.include(sensor1);
        builder.include(sensor2);
        builder.include(sensor3);
        try {
            googleMap.moveCamera(CameraUpdateFactory.newLatLngBounds(builder.build(), 100));
        } catch (Exception e) {
            googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(sensor1, 10));
        }
    }

    private void setupSwipeToRefresh() {
        if (binding == null || getContext() == null) return;
        binding.swipeRefreshLayout.setColorSchemeResources(R.color.colorPrimary, R.color.colorAccent);
        binding.swipeRefreshLayout.setOnRefreshListener(this::loadData);
    }

    public void updateDashboard(float co2, float pm25, float temp, int humidity) {
        if(binding == null) return;

        binding.tvCo2Value.setText(Float.isNaN(co2) ? "-- ppm" : String.format(Locale.getDefault(), "%.0f ppm", co2));
        binding.tvPm25Value.setText(Float.isNaN(pm25) ? "-- µg/m³" : String.format(Locale.getDefault(), "%.0f µg/m³", pm25));
        binding.tvTempValue.setText(Float.isNaN(temp) ? "-- °C" : String.format(Locale.getDefault(), "%.1f °C", temp));
        binding.tvHumidityValue.setText((humidity <= 0 && Float.isNaN(temp)) ? "-- %" : String.format(Locale.getDefault(), "%d %%", humidity));

        String currentTime = new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date());
        binding.tvLastUpdated.setText("Actualizado: " + currentTime);
    }

    private void startAutoUpdate() {
        autoUpdateRunnable = () -> {
            loadData();
            autoUpdateHandler.postDelayed(autoUpdateRunnable, 5 * 60 * 1000);
        };
        autoUpdateHandler.post(autoUpdateRunnable);
    }

    private void stopAutoUpdate() {
        if (autoUpdateRunnable != null) {
            autoUpdateHandler.removeCallbacks(autoUpdateRunnable);
        }
    }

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
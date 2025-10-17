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
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.MarkerOptions;
import com.jnm.apptesis.R;
import com.jnm.apptesis.databinding.FragmentInicioBinding;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class Inicio extends Fragment implements OnMapReadyCallback {

    private FragmentInicioBinding binding;
    private GoogleMap googleMap;
    private Handler autoUpdateHandler = new Handler(Looper.getMainLooper());
    private Runnable autoUpdateRunnable;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentInicioBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding.mapView.onCreate(savedInstanceState);
        binding.mapView.getMapAsync(this);

        setupSwipeToRefresh();
        loadData();
    }

    private void loadData() {
        showToast("Actualizando datos...");
        binding.swipeRefreshLayout.setRefreshing(true);

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            // ¡AQUÍ ES DONDE LLAMAMOS AL MÉTODO PARA LLENAR LOS DATOS!
            updateDashboard(750, 10, 22.5f, 55);
            binding.swipeRefreshLayout.setRefreshing(false);
        }, 1500);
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
        binding.swipeRefreshLayout.setColorSchemeResources(R.color.colorPrimary, R.color.colorAccent);
        binding.swipeRefreshLayout.setOnRefreshListener(this::loadData);
    }

    /**
     * ESTE ES EL MÉTODO QUE FALTABA
     * Actualiza toda la UI del dashboard con los valores recibidos.
     */
    public void updateDashboard(float co2, float pm25, float temp, int humidity) {
        // --- Actualizar Tarjeta de CO2 ---
        binding.tvCo2Value.setText(String.format(Locale.getDefault(), "%.0f ppm", co2));
        // (Aquí puedes añadir lógica para cambiar colores si quieres)

        // --- Actualizar Tarjeta de PM2.5 ---
        binding.tvPm25Value.setText(String.format(Locale.getDefault(), "%.0f µg/m³", pm25));

        // --- Actualizar Tarjeta de Temperatura ---
        binding.tvTempValue.setText(String.format(Locale.getDefault(), "%.1f °C", temp));

        // --- Actualizar Tarjeta de Humedad ---
        binding.tvHumidityValue.setText(String.format(Locale.getDefault(), "%d %%", humidity));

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
        binding.mapView.onResume();
        startAutoUpdate();
    }

    @Override
    public void onPause() {
        super.onPause();
        binding.mapView.onPause();
        stopAutoUpdate();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding.mapView.onDestroy();
        binding = null;
    }

    @Override
    public void onLowMemory() {
        super.onLowMemory();
        binding.mapView.onLowMemory();
    }

    private void showToast(String message) {
        if (getContext() != null) {
            Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
        }
    }
}

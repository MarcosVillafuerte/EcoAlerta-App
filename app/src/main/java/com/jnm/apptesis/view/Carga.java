package com.jnm.apptesis.view;

import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Bundle;
import android.util.Log;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.jnm.apptesis.MainActivity;
import com.jnm.apptesis.R;
import com.jnm.apptesis.controller.SheetDataLoader;
import com.jnm.apptesis.databinding.ActivityCargaBinding;
import com.jnm.apptesis.model.DataRepository;
import com.jnm.apptesis.model.SensorData;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.ArrayList;

public class Carga extends AppCompatActivity {

    private ActivityCargaBinding binding;
    private SheetDataLoader dataLoader;
    private static final String TAG = "CargaActivity";
    private static final String CACHE_FILE = "last_data_cache.bin";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCargaBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        try {
            Animation fadeIn = AnimationUtils.loadAnimation(this, R.anim.fade_in);
            binding.getRoot().startAnimation(fadeIn);
        } catch (Exception e) { Log.w(TAG, "Anim error"); }

        dataLoader = new SheetDataLoader();

        // --- LÓGICA CORREGIDA ---
        // 1. Siempre intentamos descargar datos nuevos primero.
        //    Esto asegura que la pantalla de Carga se vea.
        Log.d(TAG, "Iniciando descarga de datos...");
        loadDataFromInternet();
        // -------------------------
    }

    private boolean hasCache() {
        File file = new File(getFilesDir(), CACHE_FILE);
        return file.exists() && file.length() > 0;
    }

    private void loadDataFromCacheAndStart() {
        try (FileInputStream fis = openFileInput(CACHE_FILE);
             ObjectInputStream ois = new ObjectInputStream(fis)) {

            ArrayList<SensorData> dataList = (ArrayList<SensorData>) ois.readObject();

            // ¡SOLUCIÓN AL CIERRE!: Usamos el repositorio, no el Intent
            DataRepository.getInstance().setSensorData(dataList);
            startMainActivity();

        } catch (Exception e) {
            Log.e(TAG, "Error cargando caché", e);
            // Si todo falla, mostrar un diálogo de error final
            showErrorDialog("No se pudo cargar ningún dato.");
        }
    }

    private void loadDataFromInternet() {
        if (!isConnected()) {
            // Si no hay internet, mostramos el diálogo (que revisará si hay caché)
            showNoInternetDialog();
            return;
        }

        // Usamos el nuevo cargador rápido JSON
        dataLoader.fetchLatestData(new SheetDataLoader.DataLoadCallback() {
            @Override
            public void onSuccess(ArrayList<SensorData> data) {
                // Guardar en caché para la próxima
                saveDataLocally(data);

                // Guardar en repositorio y arrancar
                DataRepository.getInstance().setSensorData(data);
                startMainActivity();
            }

            @Override
            public void onError(String error) {
                // Si falla la descarga, mostramos el diálogo (que revisará si hay caché)
                Toast.makeText(Carga.this, "Error de descarga: " + error, Toast.LENGTH_LONG).show();
                showNoInternetDialog();
            }
        });
    }

    private void startMainActivity() {
        Intent intent = new Intent(Carga.this, MainActivity.class);
        startActivity(intent);
        finish();
    }

    private void saveDataLocally(ArrayList<SensorData> dataList) {
        try (FileOutputStream fos = openFileOutput(CACHE_FILE, Context.MODE_PRIVATE);
             ObjectOutputStream oos = new ObjectOutputStream(fos)) {
            oos.writeObject(dataList);
        } catch (Exception e) {
            Log.e(TAG, "Error guardando caché", e);
        }
    }

    // --- DIÁLOGO CORREGIDO ---
    // Este diálogo se llama cuando NO hay internet o la descarga FALLA
    private void showNoInternetDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle("Sin Conexión")
                .setCancelable(false);

        // Si tenemos caché, damos la opción de usarlo
        if (hasCache()) {
            builder.setMessage("No se pudo conectar. ¿Deseas ver los últimos datos guardados?");
            builder.setPositiveButton("Ver datos guardados", (dialog, which) -> loadDataFromCacheAndStart());
            builder.setNegativeButton("Reintentar", (dialog, which) -> loadDataFromInternet());
            builder.setNeutralButton("Salir", (dialog, which) -> finish());
        } else {
            // Si no hay caché, no hay nada que ver
            builder.setMessage("Se necesita conexión a internet para descargar los datos por primera vez.");
            builder.setPositiveButton("Reintentar", (dialog, which) -> loadDataFromInternet());
            builder.setNegativeButton("Salir", (dialog, which) -> finish());
        }

        builder.show();
    }

    // Diálogo para errores fatales (ej. caché corrupto)
    private void showErrorDialog(String message) {
        new AlertDialog.Builder(this)
                .setTitle("Error")
                .setMessage(message)
                .setPositiveButton("Salir", (dialog, which) -> finish())
                .setCancelable(false)
                .show();
    }

    private boolean isConnected() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return false;
        Network activeNetwork = cm.getActiveNetwork();
        NetworkCapabilities capabilities = cm.getNetworkCapabilities(activeNetwork);
        return capabilities != null && (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR));
    }
}
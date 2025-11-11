package com.jnm.apptesis.view;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.jnm.apptesis.MainActivity;
import com.jnm.apptesis.R;
import com.jnm.apptesis.controller.ExcelReader;
import com.jnm.apptesis.controller.GoogleDriveManager;
import com.jnm.apptesis.databinding.ActivityCargaBinding;
import com.jnm.apptesis.model.SensorData;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public class Carga extends AppCompatActivity {

    private ActivityCargaBinding binding; // Asumiendo que se llama 'activity_carga.xml'
    private GoogleDriveManager driveManager;
    private ExcelReader excelReader;
    private static final String TAG = "CargaActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCargaBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Configurar animación (si la tienes en R.anim.fade_in)
        try {
            Animation fadeIn = AnimationUtils.loadAnimation(this, R.anim.fade_in);
            binding.getRoot().startAnimation(fadeIn); // Aplica al layout raíz o a tu logo
        } catch (Exception e) {
            Log.w(TAG, "No se encontró la animación 'fade_in', continuando sin ella.");
        }


        // 1. Inicializar los managers
        driveManager = new GoogleDriveManager(this);
        excelReader = new ExcelReader(this);

        // 2. Iniciar la carga de datos
        loadDataAndStartApp();
    }

    private void loadDataAndStartApp() {
        Log.d(TAG, "Iniciando descarga de datos...");
        // (Opcional) Mostrar un texto de "Cargando..."
        // binding.tvLoadingStatus.setText("Conectando con el servidor...");

        driveManager.downloadLatestExcel(new GoogleDriveManager.DownloadCallback() {
            @Override
            public void onSuccess(byte[] fileData) {
                Log.d(TAG, "Descarga exitosa. " + fileData.length + " bytes.");
                // binding.tvLoadingStatus.setText("Procesando datos...");

                InputStream inputStream = new ByteArrayInputStream(fileData);

                excelReader.readExcelData(inputStream, new ExcelReader.ExcelReadCallback() {
                    @Override
                    public void onSuccess(List<SensorData> data) {
                        Log.d(TAG, "Datos procesados: " + data.size() + " registros.");
                        if (data == null || data.isEmpty()) {
                            // Error: El archivo está vacío o no se pudo leer
                            handleLoadError("No se encontraron datos en el archivo.");
                        } else {
                            // ¡ÉXITO! Iniciar MainActivity con los datos
                            startMainActivity(new ArrayList<>(data));
                        }
                    }

                    @Override
                    public void onError(String error) {
                        // Error al leer el Excel
                        handleLoadError("Error al leer el archivo: " + error);
                    }
                });
            }

            @Override
            public void onError(String error) {
                // Error al descargar de Drive
                handleLoadError("Error de descarga: " + error);
            }
        });
    }

    private void startMainActivity(ArrayList<SensorData> dataList) {
        Intent intent = new Intent(Carga.this, MainActivity.class);

        // 3. Adjuntar la lista de datos al Intent
        // Usamos ArrayList porque es Serializable
        intent.putExtra("fullSensorDataList", dataList);

        startActivity(intent);
        finish(); // Cierra la pantalla de Carga
    }

    private void handleLoadError(String errorMessage) {
        Log.e(TAG, errorMessage);
        // Usamos Handler para mostrar Toast desde un callback
        new Handler(Looper.getMainLooper()).post(() -> {
            Toast.makeText(Carga.this, errorMessage + ". Iniciando en modo sin conexión.", Toast.LENGTH_LONG).show();

            // Lanzamos la app con una lista vacía para que no se atasque.
            // Los fragmentos sabrán mostrar "Sin datos".
            startMainActivity(new ArrayList<>());
        });
    }
}
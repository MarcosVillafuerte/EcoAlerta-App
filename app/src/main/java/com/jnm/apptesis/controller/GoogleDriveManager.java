// AppTesis/app/src/main/java/com/jnm/apptesis/controller/GoogleDriveManager.java
package com.jnm.apptesis.controller;

import android.content.Context;
import android.util.Log;

import com.google.api.client.googleapis.auth.oauth2.GoogleCredential;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.services.drive.Drive;
import com.google.api.services.drive.DriveScopes;
import com.jnm.apptesis.R;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class GoogleDriveManager {

    private static final String TAG = "GoogleDriveManager";

    // --- ESTE ES EL ÚNICO DATO QUE NECESITAS ---
    // Pega aquí el ID de tu "Hoja de Cálculo de Google" (sacado de la URL)
    private static final String FILE_ID = "1AaSaIg-fBqSrLw2Zof0GlSRl8PSHi41-F6O_wzzBWqY";
    // -------------------------------------------

    // El MIME type para exportar una Hoja de Google como un archivo Excel .xlsx
    private static final String EXPORT_MIME_TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private Context context;
    private Drive driveService;
    private Executor executor;

    public GoogleDriveManager(Context context) {
        this.context = context;
        this.executor = Executors.newSingleThreadExecutor();
        initializeDriveService();
    }

    private void initializeDriveService() {
        try {
            InputStream serviceAccountStream = context.getResources()
                    .openRawResource(R.raw.service_account);

            GoogleCredential credential = GoogleCredential
                    .fromStream(serviceAccountStream)
                    .createScoped(Collections.singleton(DriveScopes.DRIVE_READONLY));

            driveService = new Drive.Builder(
                    new NetHttpTransport(),
                    new GsonFactory(),
                    credential)
                    .setApplicationName("AppTesis") // Puedes poner el nombre de tu app
                    .build();

            Log.d(TAG, "Drive Service inicializado correctamente");

        } catch (IOException e) {
            Log.e(TAG, "Error al inicializar Drive Service", e);
        }
    }

    public void downloadLatestExcel(DownloadCallback callback) {
        if (driveService == null) {
            callback.onError("Servicio de Drive no inicializado");
            return;
        }

        // Ya no buscamos, vamos directo a la descarga
        executor.execute(() -> {
            try {
                Log.d(TAG, "Iniciando descarga y exportación del archivo ID: " + FILE_ID);

                ByteArrayOutputStream outputStream = new ByteArrayOutputStream();

                // --- ESTA ES LA LÓGICA CORREGIDA ---
                // Usamos .export() en lugar de .get()
                // .export() CONVIERTE la "Hoja de Cálculo de Google" al formato .xlsx que ExcelReader SÍ puede leer.
                driveService.files().export(FILE_ID, EXPORT_MIME_TYPE)
                        .executeMediaAndDownloadTo(outputStream);
                // --- FIN DE LA LÓGICA CORREGIDA ---

                byte[] fileData = outputStream.toByteArray();

                if (fileData.length == 0) {
                    Log.e(TAG, "Error: El archivo descargado está vacío. Verifica permisos o el FILE_ID.");
                    callback.onError("El archivo está vacío o no se pudo descargar.");
                    return;
                }

                Log.d(TAG, "Archivo descargado y exportado: " + fileData.length + " bytes");
                callback.onSuccess(fileData);

            } catch (IOException e) {
                Log.e(TAG, "Error al descargar/exportar archivo", e);
                // Este error (404 Not Found) es el que te sale si el FILE_ID es incorrecto
                // o si la cuenta de servicio no tiene permiso
                callback.onError("Error de descarga: " + e.getMessage());
            }
        });
    }

    public interface DownloadCallback {
        void onSuccess(byte[] fileData);
        void onError(String error);
    }
}
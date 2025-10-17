package com.jnm.apptesis.controller;

import android.content.Context;
import android.util.Log;

import com.google.api.client.googleapis.auth.oauth2.GoogleCredential;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.services.drive.Drive;
import com.google.api.services.drive.DriveScopes;
import com.google.api.services.drive.model.File;
import com.google.api.services.drive.model.FileList;
import com.jnm.apptesis.R;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class GoogleDriveManager {

    private static final String TAG = "GoogleDriveManager";

    // CAMBIA ESTE ID POR EL DE TU CARPETA
    private static final String FOLDER_ID = "1ndGbYsqjguUO0sOI2aMoAglAOwTW4Q0h";
    private static final String FILE_NAME = "datos_sensores.xlsx";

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
            // Leer el archivo JSON de service account
            InputStream serviceAccountStream = context.getResources()
                    .openRawResource(R.raw.service_account);

            // Crear credencial
            GoogleCredential credential = GoogleCredential
                    .fromStream(serviceAccountStream)
                    .createScoped(Collections.singleton(DriveScopes.DRIVE_READONLY));

            // Inicializar Drive Service
            driveService = new Drive.Builder(
                    new NetHttpTransport(),
                    new GsonFactory(),
                    credential)
                    .setApplicationName("EcoAlerta")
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

        executor.execute(() -> {
            try {
                // Buscar archivo en la carpeta específica
                String query = "name='" + FILE_NAME + "' and '" + FOLDER_ID + "' in parents and trashed=false";

                FileList result = driveService.files().list()
                        .setQ(query)
                        .setSpaces("drive")
                        .setFields("files(id, name, modifiedTime)")
                        .setOrderBy("modifiedTime desc")
                        .setPageSize(1)
                        .execute();

                if (result.getFiles() == null || result.getFiles().isEmpty()) {
                    callback.onError("No se encontró el archivo " + FILE_NAME + " en la carpeta compartida");
                    return;
                }

                File file = result.getFiles().get(0);
                Log.d(TAG, "Archivo encontrado: " + file.getName() + " (ID: " + file.getId() + ")");

                // Descargar el archivo
                ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
                driveService.files().get(file.getId())
                        .executeMediaAndDownloadTo(outputStream);

                byte[] fileData = outputStream.toByteArray();
                Log.d(TAG, "Archivo descargado: " + fileData.length + " bytes");

                callback.onSuccess(fileData);

            } catch (IOException e) {
                Log.e(TAG, "Error al descargar archivo", e);
                callback.onError("Error al descargar: " + e.getMessage());
            }
        });
    }

    public interface DownloadCallback {
        void onSuccess(byte[] fileData);
        void onError(String error);
    }
}
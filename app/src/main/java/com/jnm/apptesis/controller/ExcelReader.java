package com.jnm.apptesis.controller;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.jnm.apptesis.model.SensorData;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class ExcelReader {

    private static final String TAG = "ExcelReader";
    // Ajustado al formato de tu Excel: 10/11/2025 15:45:01
    private static final SimpleDateFormat DATE_FORMAT_OUTPUT = new SimpleDateFormat("d/M/yyyy H:mm:ss", Locale.US);

    private final Executor executor = Executors.newSingleThreadExecutor();
    private final Handler handler = new Handler(Looper.getMainLooper());

    public interface ExcelReadCallback {
        void onSuccess(List<SensorData> sensorDataList);
        void onError(String error);
    }

    public ExcelReader(Context context) {
        // Constructor
    }

    public void readExcelData(InputStream inputStream, ExcelReadCallback callback) {
        executor.execute(() -> {
            try {
                Workbook workbook = new XSSFWorkbook(inputStream);
                List<SensorData> dataList = parseWorkbook(workbook);

                handler.post(() -> callback.onSuccess(dataList));

            } catch (Exception e) {
                Log.e(TAG, "Error leyendo Excel desde InputStream", e);
                handler.post(() -> callback.onError(e.getMessage()));
            } finally {
                try {
                    if (inputStream != null) {
                        inputStream.close();
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error cerrando InputStream", e);
                }
            }
        });
    }

    private List<SensorData> parseWorkbook(Workbook workbook) {
        List<SensorData> dataList = new ArrayList<>();
        if (workbook.getNumberOfSheets() == 0) {
            Log.w(TAG, "El archivo Excel no tiene hojas.");
            return dataList;
        }
        Sheet sheet = workbook.getSheetAt(0);
        Log.d(TAG, "Leyendo hoja: " + sheet.getSheetName() + ", Filas: " + (sheet.getLastRowNum() + 1));

        // --- ¡¡CORRECCIÓN CRÍTICA AQUÍ!! ---
        // Columnas (según tu captura de pantalla):
        // 0: Timestamp
        // 1: Temperatura
        // 2: Humedad
        // 3: CO₂
        // 4: PM1.0 (ignorado)
        // 5: PM2.5
        // 6: PM10
        // ------------------------------------
        for (int i = 1; i <= sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);
            if (row == null) {
                Log.w(TAG, "Fila " + (i + 1) + " está vacía (null), saltando.");
                continue;
            }

            try {
                String timestamp = getCellValueAsString(row.getCell(0));

                float temp = getCellValueAsFloat(row.getCell(1));
                float humidity = getCellValueAsFloat(row.getCell(2));
                float co2 = getCellValueAsFloat(row.getCell(3));
                float pm25 = getCellValueAsFloat(row.getCell(5));
                float pm10 = getCellValueAsFloat(row.getCell(6));


                if (timestamp != null && !timestamp.isEmpty()) {
                    dataList.add(new SensorData(timestamp, co2, pm25, pm10, temp, humidity));
                } else {
                    Log.w(TAG, "Fila " + (i + 1) + " omitida: Timestamp vacío.");
                }

            } catch (Exception e) {
                Log.e(TAG, "Error procesando fila " + (i + 1), e);
            }
        }
        Log.d(TAG, "Parseo completado. Registros válidos añadidos: " + dataList.size());
        return dataList;
    }

    private static String getCellValueAsString(Cell cell) {
        if (cell == null) {
            return "";
        }
        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue().trim();
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    try {
                        Date date = cell.getDateCellValue();
                        return DATE_FORMAT_OUTPUT.format(date); // Usa el formato corregido
                    } catch (Exception e) {
                        return String.valueOf(cell.getNumericCellValue());
                    }
                } else {
                    double numericValue = cell.getNumericCellValue();
                    if (numericValue == Math.floor(numericValue)) {
                        return String.valueOf((long) numericValue);
                    } else {
                        return String.valueOf(numericValue);
                    }
                }
            case BOOLEAN:
                return String.valueOf(cell.getBooleanCellValue());
            case FORMULA:
                try {
                    return cell.getStringCellValue().trim();
                } catch (IllegalStateException e) {
                    try {
                        if (DateUtil.isCellDateFormatted(cell)) {
                            Date date = cell.getDateCellValue();
                            return DATE_FORMAT_OUTPUT.format(date); // Usa el formato corregido
                        } else {
                            double numericValue = cell.getNumericCellValue();
                            if (numericValue == Math.floor(numericValue)) {
                                return String.valueOf((long) numericValue);
                            } else {
                                return String.valueOf(numericValue);
                            }
                        }
                    } catch (Exception ex) {
                        return "#ERR_FORMULA";
                    }
                }
            case BLANK:
                return "";
            default:
                return "";
        }
    }

    private static float getCellValueAsFloat(Cell cell) {
        if (cell == null) {
            return Float.NaN;
        }
        switch (cell.getCellType()) {
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    return Float.NaN;
                }
                return (float) cell.getNumericCellValue();
            case STRING:
                String stringValue = cell.getStringCellValue().trim();
                if (stringValue.isEmpty()) {
                    return Float.NaN;
                }
                try {
                    // ¡IMPORTANTE! Reemplazar coma por punto para '25,6'
                    return Float.parseFloat(stringValue.replace(',', '.'));
                } catch (NumberFormatException e) {
                    return Float.NaN;
                }
            case FORMULA:
                try {
                    if (DateUtil.isCellDateFormatted(cell)) {
                        return Float.NaN;
                    }
                    return (float) cell.getNumericCellValue();
                } catch (IllegalStateException e) {
                    try {
                        String formulaStringValue = cell.getStringCellValue().trim();
                        if (formulaStringValue.isEmpty()) return Float.NaN;
                        return Float.parseFloat(formulaStringValue.replace(',', '.'));
                    } catch (Exception ex) {
                        return Float.NaN;
                    }
                } catch (Exception e) {
                    return Float.NaN;
                }
            case BLANK:
            default:
                return Float.NaN;
        }
    }
}
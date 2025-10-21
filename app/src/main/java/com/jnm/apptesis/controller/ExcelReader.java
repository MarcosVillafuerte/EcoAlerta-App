package com.jnm.apptesis.controller;

import android.content.Context;
import android.net.Uri;
import android.util.Log; // Importar Log

import com.jnm.apptesis.model.SensorData;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DateUtil; // Importar DateUtil
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.text.SimpleDateFormat; // Importar SimpleDateFormat
import java.util.ArrayList;
import java.util.Date; // Importar Date
import java.util.List;
import java.util.Locale; // Importar Locale

public class ExcelReader {

    private static final String TAG = "ExcelReader"; // Para logs
    // Define el formato esperado de salida para las fechas leídas de Excel
    private static final SimpleDateFormat DATE_FORMAT_OUTPUT = new SimpleDateFormat("MM/dd/yyyy HH:mm", Locale.US);

    // Método original (desde URI) - Sin cambios
    public static List<SensorData> readExcelFile(Context context, Uri fileUri) {
        List<SensorData> dataList = new ArrayList<>();
        try (InputStream inputStream = context.getContentResolver().openInputStream(fileUri);
             Workbook workbook = new XSSFWorkbook(inputStream)) {
            dataList = parseWorkbook(workbook);
        } catch (Exception e) {
            Log.e(TAG, "Error reading Excel from URI: " + fileUri, e);
        }
        return dataList;
    }

    // Método para leer desde bytes - Sin cambios
    public static List<SensorData> readExcelFromBytes(byte[] fileData) {
        List<SensorData> dataList = new ArrayList<>();
        try (ByteArrayInputStream inputStream = new ByteArrayInputStream(fileData);
             Workbook workbook = new XSSFWorkbook(inputStream)) {
            dataList = parseWorkbook(workbook);
        } catch (Exception e) {
            Log.e(TAG, "Error reading Excel from byte array", e);
        }
        return dataList;
    }

    // Método para parsear el workbook - Sin cambios estructurales, usa el nuevo getCellValueAsString
    private static List<SensorData> parseWorkbook(Workbook workbook) {
        List<SensorData> dataList = new ArrayList<>();
        // Asumiendo que los datos están en la primera hoja
        if (workbook.getNumberOfSheets() == 0) {
            Log.w(TAG, "El archivo Excel no tiene hojas.");
            return dataList;
        }
        Sheet sheet = workbook.getSheetAt(0);
        Log.d(TAG, "Leyendo hoja: " + sheet.getSheetName() + ", Filas: " + (sheet.getLastRowNum() + 1));


        // Saltar la primera fila (encabezados) - Empezar desde i = 1
        for (int i = 1; i <= sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);
            if (row == null) {
                Log.w(TAG, "Fila " + (i + 1) + " está vacía (null), saltando.");
                continue; // Saltar filas completamente vacías
            }

            try {
                // Obtener valores usando los métodos actualizados
                String timestamp = getCellValueAsString(row.getCell(0)); // Columna 0 para Timestamp
                float co2 = getCellValueAsFloat(row.getCell(1));       // Columna 1 para CO2
                float pm25 = getCellValueAsFloat(row.getCell(2));      // Columna 2 para PM2.5
                float pm10 = getCellValueAsFloat(row.getCell(3));      // Columna 3 para PM10
                float temp = getCellValueAsFloat(row.getCell(4));      // Columna 4 para Temperatura
                float humidity = getCellValueAsFloat(row.getCell(5));  // Columna 5 para Humedad

                // Solo añadir si el timestamp no está vacío (importante para el gráfico de barras)
                if (timestamp != null && !timestamp.isEmpty()) {
                    dataList.add(new SensorData(timestamp, co2, pm25, pm10, temp, humidity));
                    // Log para verificar algunos datos leídos
                    // if (i < 5) { // Loguear solo las primeras filas para no llenar
                    //    Log.v(TAG, "Fila " + (i+1) + ": T=" + timestamp + ", Temp=" + temp + ", Hum=" + humidity);
                    //}
                } else {
                    Log.w(TAG, "Fila " + (i + 1) + " omitida: Timestamp vacío o inválido.");
                }

            } catch (Exception e) {
                Log.e(TAG, "Error procesando fila " + (i + 1), e);
                // Opcional: podrías decidir continuar con la siguiente fila o detenerte
            }
        }
        Log.d(TAG, "Parseo completado. Registros válidos añadidos: " + dataList.size());
        return dataList;
    }

    // --- MÉTODO getCellValueAsString ACTUALIZADO ---
    private static String getCellValueAsString(Cell cell) {
        if (cell == null) {
            return ""; // Celda vacía
        }

        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue().trim(); // Devolver texto directamente (quitando espacios extra)

            case NUMERIC:
                // VERIFICAR SI ES UNA FECHA
                if (DateUtil.isCellDateFormatted(cell)) {
                    try {
                        Date date = cell.getDateCellValue(); // Obtener como objeto Date
                        return DATE_FORMAT_OUTPUT.format(date); // Formatear al String deseado
                    } catch (Exception e) {
                        Log.e(TAG, "Error formateando celda de fecha numérica: " + cell.getAddress(), e);
                        // Devolver el número como texto si falla el formateo de fecha
                        return String.valueOf(cell.getNumericCellValue());
                    }
                } else {
                    // Si es número pero no fecha, devolverlo como texto
                    // (Podría necesitar manejo especial para evitar decimales innecesarios si son enteros)
                    double numericValue = cell.getNumericCellValue();
                    if (numericValue == Math.floor(numericValue)) { // Es un entero?
                        return String.valueOf((long) numericValue); // Convertir a long para quitar ".0"
                    } else {
                        return String.valueOf(numericValue); // Devolver con decimales si los tiene
                    }
                }

            case BOOLEAN:
                return String.valueOf(cell.getBooleanCellValue());

            case FORMULA:
                // Intentar evaluar la fórmula y obtener el resultado como texto
                try {
                    // Para fórmulas que devuelven texto
                    return cell.getStringCellValue().trim();
                } catch (IllegalStateException e) {
                    // Para fórmulas que devuelven número (incluyendo fechas)
                    try {
                        if (DateUtil.isCellDateFormatted(cell)) {
                            Date date = cell.getDateCellValue();
                            return DATE_FORMAT_OUTPUT.format(date);
                        } else {
                            double numericValue = cell.getNumericCellValue();
                            if (numericValue == Math.floor(numericValue)) {
                                return String.valueOf((long) numericValue);
                            } else {
                                return String.valueOf(numericValue);
                            }
                        }
                    } catch (Exception ex) {
                        Log.e(TAG, "Error evaluando fórmula en celda: " + cell.getAddress(), ex);
                        return "#ERR_FORMULA"; // Indicar error en fórmula
                    }
                }

            case BLANK: // Celda explícitamente en blanco
                return "";

            default: // Otros tipos (error, etc.)
                return "";
        }
    }


    // --- MÉTODO getCellValueAsFloat ACTUALIZADO (más robusto) ---
    private static float getCellValueAsFloat(Cell cell) {
        if (cell == null) {
            return Float.NaN; // Usar NaN para indicar ausencia de valor numérico válido
        }

        switch (cell.getCellType()) {
            case NUMERIC:
                // Verificar que no sea una fecha (aunque no debería pasar si se llama para columnas numéricas)
                if (DateUtil.isCellDateFormatted(cell)) {
                    Log.w(TAG,"Se intentó leer una celda de fecha (" + cell.getAddress() + ") como número flotante.");
                    return Float.NaN;
                }
                return (float) cell.getNumericCellValue();

            case STRING:
                String stringValue = cell.getStringCellValue().trim();
                if (stringValue.isEmpty()) {
                    return Float.NaN; // String vacío no es un número válido
                }
                try {
                    // Intentar convertir texto a número (considerando comas o puntos decimales si es necesario)
                    // Aquí asumimos punto decimal. Si tu Excel usa coma, necesitarías reemplazarla:
                    // stringValue = stringValue.replace(',', '.');
                    return Float.parseFloat(stringValue);
                } catch (NumberFormatException e) {
                    Log.w(TAG, "No se pudo convertir el texto '" + stringValue + "' a número flotante en celda " + cell.getAddress());
                    return Float.NaN; // Indicar que no se pudo convertir
                }

            case FORMULA:
                try {
                    // Intentar evaluar la fórmula como número
                    if (DateUtil.isCellDateFormatted(cell)) { // Si la fórmula devuelve fecha
                        Log.w(TAG,"Se intentó leer resultado de fórmula de fecha (" + cell.getAddress() + ") como número flotante.");
                        return Float.NaN;
                    }
                    return (float) cell.getNumericCellValue();
                } catch (IllegalStateException e) {
                    // Si la fórmula devuelve texto, intentar convertirlo
                    try {
                        String formulaStringValue = cell.getStringCellValue().trim();
                        if (formulaStringValue.isEmpty()) return Float.NaN;
                        // formulaStringValue = formulaStringValue.replace(',', '.'); // Si usa comas
                        return Float.parseFloat(formulaStringValue);
                    } catch (Exception ex) {
                        Log.e(TAG, "Error evaluando fórmula o convirtiendo su resultado a número en celda: " + cell.getAddress(), ex);
                        return Float.NaN;
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error general evaluando fórmula en celda: " + cell.getAddress(), e);
                    return Float.NaN;
                }

            case BLANK:
            case BOOLEAN: // Booleano no es flotante
            case ERROR:   // Error explícito en celda
            default:
                return Float.NaN; // Otros tipos no son números flotantes válidos
        }
    }
}
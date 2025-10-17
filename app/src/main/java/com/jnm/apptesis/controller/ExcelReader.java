package com.jnm.apptesis.controller;

import android.content.Context;
import android.net.Uri;

import com.jnm.apptesis.model.SensorData;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public class ExcelReader {

    // Método original (desde URI)
    public static List<SensorData> readExcelFile(Context context, Uri fileUri) {
        List<SensorData> dataList = new ArrayList<>();

        try (InputStream inputStream = context.getContentResolver().openInputStream(fileUri);
             Workbook workbook = new XSSFWorkbook(inputStream)) {

            dataList = parseWorkbook(workbook);

        } catch (Exception e) {
            e.printStackTrace();
        }

        return dataList;
    }

    public static List<SensorData> readExcelFromBytes(byte[] fileData) {
        List<SensorData> dataList = new ArrayList<>();

        try (ByteArrayInputStream inputStream = new ByteArrayInputStream(fileData);
             Workbook workbook = new XSSFWorkbook(inputStream)) {

            dataList = parseWorkbook(workbook);

        } catch (Exception e) {
            e.printStackTrace();
        }

        return dataList;
    }

    private static List<SensorData> parseWorkbook(Workbook workbook) {
        List<SensorData> dataList = new ArrayList<>();
        Sheet sheet = workbook.getSheetAt(0);

        // Saltar la primera fila (encabezados)
        for (int i = 1; i <= sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);
            if (row != null) {
                String timestamp = getCellValueAsString(row.getCell(0));
                float co2 = getCellValueAsFloat(row.getCell(1));
                float pm25 = getCellValueAsFloat(row.getCell(2));
                float pm10 = getCellValueAsFloat(row.getCell(3));
                float temp = getCellValueAsFloat(row.getCell(4));
                float humidity = getCellValueAsFloat(row.getCell(5));

                dataList.add(new SensorData(timestamp, co2, pm25, pm10, temp, humidity));
            }
        }

        return dataList;
    }

    private static String getCellValueAsString(Cell cell) {
        if (cell == null) return "";
        switch (cell.getCellType()) {
            case STRING: return cell.getStringCellValue();
            case NUMERIC: return String.valueOf(cell.getNumericCellValue());
            default: return "";
        }
    }

    private static float getCellValueAsFloat(Cell cell) {
        if (cell == null) return 0f;
        switch (cell.getCellType()) {
            case NUMERIC: return (float) cell.getNumericCellValue();
            case STRING:
                try {
                    return Float.parseFloat(cell.getStringCellValue());
                } catch (NumberFormatException e) {
                    return 0f;
                }
            default: return 0f;
        }
    }
}
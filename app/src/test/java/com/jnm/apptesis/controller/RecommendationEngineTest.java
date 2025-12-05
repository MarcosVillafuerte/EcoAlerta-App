package com.jnm.apptesis.controller;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

/**
 * Pruebas unitarias para la clase RecommendationEngine.
 * Corresponde al Caso de Prueba <<CA001>> (Validación de lógica y límites).
 */
public class RecommendationEngineTest {

    // CA001 - Test 1: Clasificación CO₂ (Límite Superior "Excelente")
    @Test
    public void test01_CO2Recommendation_LimiteSuperiorExcelente() {
        float co2Value = 399.9f;
        String expected = "✅ Excelente: Nivel de CO₂ óptimo. Aire fresco y saludable.";
        String actual = RecommendationEngine.getCO2Recommendation(co2Value);
        assertEquals(expected, actual);
    }

    // CA001 - Test 2: Clasificación CO₂ (Límite Inferior para 'medium' en getCO2Level)
    @Test
    public void test02_CO2Level_LimiteInferiorMedium() {
        float co2Value = 1000.0f;
        String expected = "medium";
        String actual = RecommendationEngine.getCO2Level(co2Value);
        assertEquals(expected, actual);
    }

    // CA001 - Test 3: Clasificación PM2.5 (Límite Superior "Moderado")
    @Test
    public void test03_PMRecommendation_LimiteSuperiorModerado() {
        float pm25Value = 35.39f;
        String expected = "⚠️ Moderado: Aceptable, pero sensibles deben limitar esfuerzos prolongados.";
        String actual = RecommendationEngine.getPMRecommendation(pm25Value);
        assertEquals(expected, actual);
    }

    // CA001 - Test 4: Clasificación Humedad (Límite Inferior para "Humedad baja")
    @Test
    public void test04_TempHumidityRecommendation_LimiteInferiorHumedad() {
        float temp = 20.0f;
        float humidity = 29.9f;
        String expected = "✅ Temperatura confortable. Humedad baja: Usa humidificador para evitar sequedad.";
        String actual = RecommendationEngine.getTempHumidityRecommendation(temp, humidity);
        assertEquals(expected, actual);
    }

    // CA001 - Test 5: Clasificación Temperatura (Límite Superior de Confort)
    @Test
    public void test05_TempHumidityRecommendation_TempLimiteConfort() {
        float temp = 26.0f;
        float humidity = 50.0f;
        String expected = "✅ Temperatura confortable. Humedad ideal.";
        String actual = RecommendationEngine.getTempHumidityRecommendation(temp, humidity);
        assertEquals(expected, actual);
    }
}
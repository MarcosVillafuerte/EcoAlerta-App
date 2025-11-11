package com.jnm.apptesis.controller;

public class RecommendationEngine {

    public static String getCO2Recommendation(float co2Value) {
        if (co2Value < 400) {
            return "✅ Excelente: Nivel de CO₂ óptimo. Aire fresco y saludable.";
        } else if (co2Value < 1000) {
            return "⚠️ Aceptable: Niveles normales. Mantén ventilación adecuada.";
        } else if (co2Value < 2000) {
            return "⚠️ Moderado: Aumenta la ventilación. Pueden aparecer síntomas de somnolencia.";
        } else if (co2Value < 5000) {
            return "🚨 Alto: Ventila inmediatamente. Riesgo de dolor de cabeza y fatiga.";
        } else {
            return "🆘 Crítico: Abandona el área y ventila. Riesgo para la salud.";
        }
    }

    public static String getPMRecommendation(float pm25Value) {
        if (pm25Value < 12) {
            return "✅ Bueno: Calidad del aire óptima para actividades al aire libre.";
        } else if (pm25Value < 35.4) {
            return "⚠️ Moderado: Aceptable, pero sensibles deben limitar esfuerzos prolongados.";
        } else if (pm25Value < 55.4) {
            return "🚨 Dañino para grupos sensibles: Usa mascarilla si eres vulnerable.";
        } else if (pm25Value < 150.4) {
            return "🆘 Dañino: Evita actividades al aire libre. Usa mascarilla.";
        } else {
            return "☠️ Muy dañino: Permanece en interiores con purificadores de aire.";
        }
    }

    public static String getTempHumidityRecommendation(float temp, float humidity) {
        StringBuilder recommendation = new StringBuilder();

        if (temp < 18) {
            recommendation.append("🥶 Frío: Aumenta la calefacción. ");
        } else if (temp > 26) {
            recommendation.append("🥵 Calor: Mejora la ventilación o usa aire acondicionado. ");
        } else {
            recommendation.append("✅ Temperatura confortable. ");
        }

        if (humidity < 30) {
            recommendation.append("Humedad baja: Usa humidificador para evitar sequedad.");
        } else if (humidity > 60) {
            recommendation.append("Humedad alta: Usa deshumidificador para prevenir moho.");
        } else {
            recommendation.append("Humedad ideal.");
        }

        return recommendation.toString();
    }

    public static int getCO2Color(float co2Value) {
        if (co2Value < 1000) return 0xFF4CAF50; // Verde
        if (co2Value < 2000) return 0xFFFFC107; // Amarillo
        if (co2Value < 5000) return 0xFFFF9800; // Naranja
        return 0xFFF44336; // Rojo
    }

    public static int getPMColor(float pm25Value) {
        if (pm25Value < 12) return 0xFF4CAF50;
        if (pm25Value < 35.4) return 0xFFFFC107;
        if (pm25Value < 55.4) return 0xFFFF9800;
        return 0xFFF44336;
    }
    public static String getCO2Level(float co2Value) {
        if (co2Value > 2000) {
            return "high";
        } else if (co2Value > 1000) {
            return "medium";
        } else {
            return "low";
        }
    }
    public static String getTempRecommendation(float temperature) {
        if (temperature > 28) {
            return "Hace calor. Busca sombra y mantente hidratado.";
        } else if (temperature < 15) {
            return "Hace frío. Abrígate bien al salir.";
        } else {
            return "La temperatura es agradable.";
        }
    }
    public static String getHumidityRecommendation(float humidity) {
        if (humidity < 30) {
            return "Humedad baja. Puede causar resequedad en la piel y garganta.";
        } else if (humidity > 70) {
            return "Humedad alta. Ventilar para reducir el riesgo de moho.";
        } else {
            return "Humedad en rango confortable y saludable.";
        }
    }


}
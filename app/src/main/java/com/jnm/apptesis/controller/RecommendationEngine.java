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

        if (temp < 16) {
            recommendation.append("❄️ Ambiente frío: Se recomienda calefacción o abrigo. ");
        } else if (temp < 19) {
            recommendation.append("🥶 Fresco: Puede requerir ropa abrigada en interiores. ");
        } else if (temp > 28) {
            recommendation.append("🔥 Calor excesivo: Riesgo de estrés térmico. Ventila o hidrátate. ");
        } else if (temp > 25) {
            recommendation.append("🥵 Cálido: Mejora la ventilación para mayor confort. ");
        } else {
            recommendation.append("✅ Zona de confort térmico. ");
        }

        if (humidity < 30) {
            recommendation.append("💧 Aire muy seco: Puede irritar ojos y garganta.");
        } else if (humidity > 70) {
            recommendation.append("🌫️ Humedad alta: Riesgo de formación de moho y ácaros. Ventilar.");
        } else if (humidity > 60) {
            recommendation.append("⚠️ Humedad elevada: Sensación térmica aumentada.");
        } else {
            recommendation.append("✅ Humedad en rango óptimo.");
        }

        return recommendation.toString();
    }

    public static int getCO2Color(float co2Value) {
        if (co2Value < 1000) return 0xFF4CAF50;
        if (co2Value < 2000) return 0xFFFFC107;
        if (co2Value < 5000) return 0xFFFF9800;
        return 0xFFF44336;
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
        } else if (co2Value >= 1000) {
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
    public static int getTempColor(float temp) {
        if (temp < 16 || temp > 28) return 0xFFFF9800;
        if (temp < 19 || temp > 25) return 0xFFFFC107;
        return 0xFF4CAF50; // Verde (Confort)
    }

    public static int getHumidityColor(float humidity) {
        if (humidity < 30 || humidity > 70) return 0xFFFF9800;
        if (humidity > 60) return 0xFFFFC107;
        return 0xFF4CAF50;
    }

    public static String getTempStatusTitle(float temp) {
        if (temp < 16) return "FRIO";
        if (temp < 19) return "FRESCO";
        if (temp > 28) return "CALOR EXCESIVO";
        if (temp > 25) return "CALOR";
        return "CONFORTABLE";
    }

    public static String getHumidityStatusTitle(float humidity) {
        if (humidity < 30) return "AIRE SECO";
        if (humidity > 70) return "HUMEDAD ALTA";
        if (humidity > 60) return "HUMEDAD ELEVADA";
        return "HUMEDAD ÓPTIMA";
    }

    public static String getTempAction(float temp) {
        if (temp < 19) return "• Usar calefacción o ropa abrigada.\n• Cerrar ventanas si hay corriente fría.";
        if (temp > 25) return "• Aumentar ventilación o usar aire acondicionado.\n• Mantenerse hidratado.";
        return "• No se requieren acciones.\n• Temperatura ideal para trabajar/descansar.";
    }

    public static String getHumidityAction(float humidity) {
        if (humidity < 30) return "• Usar humidificador.\n• Beber agua frecuentemente.";
        if (humidity > 60) return "• Usar deshumidificador.\n• Ventilar para evitar moho.";
        return "• Humedad en rango saludable.";
    }


}
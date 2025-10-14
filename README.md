# 🌱 EcoAlerta - Sistema de Monitoreo de Calidad del Aire

Aplicación Android para monitorear en tiempo real la calidad del aire mediante sensores IoT (Arduino) con almacenamiento en Google Drive.

## 📱 Características

- ✅ Monitoreo de CO₂ (ppm)
- ✅ Monitoreo de Material Particulado (PM2.5 y PM10)
- ✅ Medición de Temperatura y Humedad
- ✅ Gráficos interactivos (LineChart, BarChart, PieChart)
- ✅ Sistema de recomendaciones basado en niveles
- ✅ Integración automática con Google Drive
- ✅ Sin necesidad de login de usuario

## 🛠️ Tecnologías

- **Lenguaje:** Java
- **IDE:** Android Studio 2025.1.2.11
- **MinSDK:** 24 (Android 7.0)
- **TargetSDK:** 36
- **Bibliotecas:**
    - Apache POI (lectura de Excel)
    - MPAndroidChart (gráficos)
    - Google Drive API (descarga automática)
    - Material Design Components

## 📋 Prerequisitos

- Android Studio 2025.1+
- JDK 11+
- Cuenta de Google Cloud con Drive API habilitada
- Service Account configurada

## 🔧 Configuración

### 1. Clonar el repositorio
```bash
git clone https://github.com/TU_USUARIO/EcoAlerta.git
cd EcoAlerta
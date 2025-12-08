package com.jnm.apptesis.view;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.LifecycleOwnerKt;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import com.google.ai.client.generativeai.GenerativeModel;
import com.google.ai.client.generativeai.java.GenerativeModelFutures;
import com.google.ai.client.generativeai.type.Content;
import com.google.ai.client.generativeai.type.GenerateContentResponse;
import com.google.common.util.concurrent.FutureCallback;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;
import com.jnm.apptesis.BuildConfig;
import com.jnm.apptesis.R;
import com.jnm.apptesis.controller.RecommendationEngine;
import com.jnm.apptesis.databinding.ActivityRecommendationDetailBinding;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class RecommendationDetailActivity extends AppCompatActivity {

    private ActivityRecommendationDetailBinding binding;

    // Constantes de tipos de sensor
    public static final String TYPE_CO2 = "CO2";
    public static final String TYPE_PM25 = "PM25";
    public static final String TYPE_TEMP = "TEMP";
    public static final String TYPE_HUMIDITY = "HUMIDITY";

    // URLs externas
    private static final String URL_MINAM = "https://sinia.minam.gob.pe/temas/calidad-aire";
    private static final String URL_EPA = "https://www.epa.gov/indoor-air-quality-iaq";

    // Configuración de Gemini
    private static final String GEMINI_API_KEY = BuildConfig.GEMINI_API_KEY;

    private static final String MODEL_NAME = "gemini-2.5-flash";

    private GenerativeModelFutures model;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRecommendationDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // 1. Configurar Toolbar
        setSupportActionBar(binding.toolbarRecommendation);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Recomendaciones");
        }

        // 2. Inicializar el modelo de IA
        GenerativeModel gm = new GenerativeModel(MODEL_NAME, GEMINI_API_KEY);
        model = GenerativeModelFutures.from(gm);

        // 3. Configurar botones
        setupLinks();

        // 4. Obtener datos del Intent
        String recommendationType = getIntent().getStringExtra("RECOMMENDATION_TYPE");
        String currentValue = getIntent().getStringExtra("CURRENT_VALUE");
        String currentStatus = getIntent().getStringExtra("CURRENT_STATUS");

        if (recommendationType == null) {
            finish();
            return;
        }

        // 5. Configurar UI
        setupUIForPollutant(recommendationType, currentStatus, currentValue);

        // 6. Consultar a la IA
        consultarGemini(recommendationType, currentValue, currentStatus);
    }

    private void consultarGemini(String type, String value, String status) {
        binding.tvExplicacion.setText("Consultando a la IA de EcoAlerta... 🤖");

        String prompt = "Actúa como un experto ambiental. " +
                "El sensor indica: " + type + " con un valor de " + value + " (" + status + "). " +
                "En un párrafo breve (máximo 40 palabras) y lenguaje sencillo, explica: " +
                "¿Qué significa este nivel específico para la salud humana o el confort? " +
                "No des recomendaciones, solo explica el impacto.";

        Content content = new Content.Builder().addText(prompt).build();

        Executor executor = Executors.newSingleThreadExecutor();
        ListenableFuture<GenerateContentResponse> response = model.generateContent(content);

        Futures.addCallback(response, new FutureCallback<GenerateContentResponse>() {
            @Override
            public void onSuccess(GenerateContentResponse result) {
                String aiText = result.getText();
                runOnUiThread(() -> {
                    if (aiText != null) {
                        binding.tvExplicacion.setText("✨ " + aiText.trim());
                    }
                });
            }

            @Override
            public void onFailure(Throwable t) {
                Log.e("GeminiError", "Error al conectar con IA: " + t.getMessage());
                runOnUiThread(() -> {
                    // Si falla, mostramos el texto predeterminado
                    binding.tvExplicacion.setText(obtenerExplicacionDefault(type, status));
                });
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private String obtenerExplicacionDefault(String type, String status) {
        if (type.equals(TYPE_TEMP)) return RecommendationEngine.getTempRecommendation(0);
        if (type.equals(TYPE_HUMIDITY)) return RecommendationEngine.getHumidityRecommendation(0);
        return "El nivel es " + status + ". Consulte las acciones recomendadas para más detalles.";
    }

    private void setupLinks() {
        binding.btnLinkMinam.setOnClickListener(v -> startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(URL_MINAM))));
        binding.btnLinkEpa.setOnClickListener(v -> startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(URL_EPA))));
    }

    private void setupUIForPollutant(String type, String status, String value) {
        String pollutantTitle = "Contaminante";
        int pollutantIconRes = R.drawable.ic_home;

        if (status == null) status = "BUENO";
        if (value == null) value = "--";

        float numericValue = 0f;
        boolean hasValue = false;
        try {
            String cleanValue = value.replaceAll("[^0-9.-]", "");
            numericValue = Float.parseFloat(cleanValue);
            hasValue = true;
        } catch (Exception e) {
            hasValue = false;
        }

        switch (type) {
            case TYPE_CO2:
                pollutantTitle = "Dióxido de Carbono (CO₂)";
                pollutantIconRes = R.drawable.ic_co2;
                break;
            case TYPE_PM25:
                pollutantTitle = "Material Particulado (PM2.5)";
                pollutantIconRes = R.drawable.ic_pm;
                break;
            case TYPE_TEMP:
                pollutantTitle = "Temperatura";
                pollutantIconRes = R.drawable.ic_thermostat;
                break;
            case TYPE_HUMIDITY:
                pollutantTitle = "Humedad";
                pollutantIconRes = R.drawable.ic_cloud;
                break;
        }

        int colorFondo;
        int colorTextoIcono;
        String tituloNivel;
        String explicacion;
        String acciones;

        if (hasValue && (type.equals(TYPE_TEMP) || type.equals(TYPE_HUMIDITY))) {
            boolean isGood;
            boolean isModerate;

            if (type.equals(TYPE_TEMP)) {
                isGood = (numericValue >= 19 && numericValue <= 25);
                isModerate = (numericValue >= 16 && numericValue < 19) || (numericValue > 25 && numericValue <= 28);
                tituloNivel = "Nivel: " + RecommendationEngine.getTempStatusTitle(numericValue);
                acciones = RecommendationEngine.getTempAction(numericValue);
                explicacion = RecommendationEngine.getTempRecommendation(numericValue);
            } else {
                isGood = (numericValue >= 30 && numericValue <= 60);
                isModerate = (numericValue > 60 && numericValue <= 70) || (numericValue >= 20 && numericValue < 30);
                tituloNivel = "Nivel: " + RecommendationEngine.getHumidityStatusTitle(numericValue);
                acciones = RecommendationEngine.getHumidityAction(numericValue);
                explicacion = RecommendationEngine.getHumidityRecommendation(numericValue);
            }

            if (isGood) {
                colorFondo = ContextCompat.getColor(this, R.color.aire_bueno_fondo);
                colorTextoIcono = ContextCompat.getColor(this, R.color.aire_bueno_texto_icono);
            } else if (isModerate) {
                colorFondo = ContextCompat.getColor(this, R.color.aire_moderado_fondo);
                colorTextoIcono = ContextCompat.getColor(this, R.color.aire_moderado_texto_icono);
            } else {
                colorFondo = ContextCompat.getColor(this, R.color.aire_malo_fondo);
                colorTextoIcono = ContextCompat.getColor(this, R.color.aire_malo_texto_icono);
            }

        } else {
            switch (status.toUpperCase()) {
                case "MODERADO":
                    colorFondo = ContextCompat.getColor(this, R.color.aire_moderado_fondo);
                    colorTextoIcono = ContextCompat.getColor(this, R.color.aire_moderado_texto_icono);
                    tituloNivel = "Nivel: Moderado";
                    acciones = "• Reducir actividad física intensa al aire libre.\n• Considerar ventilar espacios cerrados.";
                    explicacion = "El nivel es moderado. Puede afectar a grupos sensibles.";
                    break;
                case "MALO":
                    colorFondo = ContextCompat.getColor(this, R.color.aire_malo_fondo);
                    colorTextoIcono = ContextCompat.getColor(this, R.color.aire_malo_texto_icono);
                    tituloNivel = "Nivel: Malo";
                    acciones = "• ¡Ventilar inmediatamente!\n• Evitar permanencia prolongada.\n• Usar purificadores.";
                    explicacion = "El nivel es malo. La calidad del aire es perjudicial.";
                    break;
                case "BUENO":
                default:
                    colorFondo = ContextCompat.getColor(this, R.color.aire_bueno_fondo);
                    colorTextoIcono = ContextCompat.getColor(this, R.color.aire_bueno_texto_icono);
                    tituloNivel = "Nivel: Bueno";
                    acciones = "• No se requieren acciones especiales.\n• Mantener ventilación regular.";
                    explicacion = "El nivel es bueno. La calidad del ambiente es óptima.";
                    break;
            }
        }

        binding.layoutEstadoDetalle.setBackgroundColor(colorFondo);
        binding.ivIconoDetalle.setImageResource(pollutantIconRes);
        binding.ivIconoDetalle.setColorFilter(colorTextoIcono);
        binding.tvPollutantTitle.setText(pollutantTitle);
        binding.tvPollutantTitle.setTextColor(colorTextoIcono);
        binding.tvNivelTituloDetalle.setText(tituloNivel);
        binding.tvNivelTituloDetalle.setTextColor(colorTextoIcono);
        binding.tvCurrentValueDetail.setText(value);
        binding.tvCurrentValueDetail.setTextColor(colorTextoIcono);
        binding.tvAccionInmediata.setText(acciones);
        binding.tvExplicacion.setText(explicacion);

        if (type.equals(TYPE_CO2)) binding.btnLinkEpa.setVisibility(View.VISIBLE);
        else binding.btnLinkEpa.setVisibility(View.GONE);
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}
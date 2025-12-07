package com.jnm.apptesis.view;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;

import com.jnm.apptesis.R;
import com.jnm.apptesis.controller.RecommendationEngine;
import com.jnm.apptesis.databinding.ActivityRecommendationDetailBinding;

public class RecommendationDetailActivity extends AppCompatActivity {

    private ActivityRecommendationDetailBinding binding;

    // Constantes para los tipos
    public static final String TYPE_CO2 = "CO2";
    public static final String TYPE_PM25 = "PM25";
    public static final String TYPE_TEMP = "TEMP";
    public static final String TYPE_HUMIDITY = "HUMIDITY";
    
    private static final String URL_MINAM = "https://sinia.minam.gob.pe/temas/calidad-aire"; // SINIA - Perú
    private static final String URL_EPA = "https://www.epa.gov/indoor-air-quality-iaq";      // EPA - Indoor Air Quality

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRecommendationDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbarRecommendation);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Recomendaciones");
        }

        setupLinks();

        String recommendationType = getIntent().getStringExtra("RECOMMENDATION_TYPE");
        String currentValue = getIntent().getStringExtra("CURRENT_VALUE");
        String currentStatus = getIntent().getStringExtra("CURRENT_STATUS");

        if (recommendationType == null) {
            Log.e("RecDetailActivity", "RECOMMENDATION_TYPE no fue pasado en el Intent.");
            finish();
            return;
        }

        setupUIForPollutant(recommendationType, currentStatus, currentValue);
    }

    private void setupLinks() {

        binding.btnLinkMinam.setOnClickListener(v -> {
            try {
                Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(URL_MINAM));
                startActivity(browserIntent);
            } catch (Exception e) {
                Log.e("Links", "Error al abrir link MINAM", e);
            }
        });


        binding.btnLinkEpa.setOnClickListener(v -> {
            try {
                Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(URL_EPA));
                startActivity(browserIntent);
            } catch (Exception e) {
                Log.e("Links", "Error al abrir link EPA", e);
            }
        });
    }

    private void setupUIForPollutant(String type, String status, String value) {
        String pollutantTitle = "Contaminante";
        int pollutantIconRes = R.drawable.ic_home;

        // Limpieza básica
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
                    acciones = "• ¡Ventilar inmediatamente!\n• Evitar la permanencia prolongada en esta área.\n• Usar purificadores.";
                    explicacion = "El nivel es malo. La calidad del aire es perjudicial.";
                    break;

                case "BUENO":
                default:
                    colorFondo = ContextCompat.getColor(this, R.color.aire_bueno_fondo);
                    colorTextoIcono = ContextCompat.getColor(this, R.color.aire_bueno_texto_icono);
                    tituloNivel = "Nivel: Bueno";
                    acciones = "• No se requieren acciones especiales.\n• Mantener la ventilación regular.";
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

        if (type.equals(TYPE_CO2)) {
            binding.btnLinkEpa.setVisibility(View.VISIBLE);
        } else {
            binding.btnLinkEpa.setVisibility(View.GONE);
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}
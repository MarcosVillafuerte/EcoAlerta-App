// AppTesis/app/src/main/java/com/jnm/apptesis/view/RecommendationDetailActivity.java

package com.jnm.apptesis.view;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import android.os.Bundle;
import android.util.Log;
import android.view.View;

import com.jnm.apptesis.R;
import com.jnm.apptesis.databinding.ActivityRecommendationDetailBinding;

public class RecommendationDetailActivity extends AppCompatActivity {

    private ActivityRecommendationDetailBinding binding;

    // Constantes para los tipos
    public static final String TYPE_CO2 = "CO2";
    public static final String TYPE_PM25 = "PM25";
    public static final String TYPE_TEMP = "TEMP";
    public static final String TYPE_HUMIDITY = "HUMIDITY";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRecommendationDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Configurar el Toolbar
        setSupportActionBar(binding.toolbarRecommendation);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setTitle("Recomendaciones"); // Título genérico

        // --- Lógica para leer el Intent ---
        String recommendationType = getIntent().getStringExtra("RECOMMENDATION_TYPE");
        String currentValue = getIntent().getStringExtra("CURRENT_VALUE"); // Ej: "515 ppm"
        String currentStatus = getIntent().getStringExtra("CURRENT_STATUS"); // Ej: "BUENO"

        if (recommendationType == null) {
            // Manejar error si no se pasa el tipo
            Log.e("RecDetailActivity", "RECOMMENDATION_TYPE no fue pasado en el Intent.");
            finish(); // Cierra la actividad si no hay tipo
            return;
        }

        // Llamamos a la función principal que configura TODA la UI
        setupUIForPollutant(recommendationType, currentStatus, currentValue);
    }

    /**
     * Configura toda la UI de la actividad basado en el tipo de contaminante,
     * su estado y su valor.
     */
    private void setupUIForPollutant(String type, String status, String value) {

        // --- 1. Definir valores por defecto ---
        String pollutantTitle = "Contaminante";
        int pollutantIconRes = R.drawable.ic_home; // Icono por defecto

        // (Valores de ejemplo si no se pasan)
        if (status == null) status = "BUENO";
        if (value == null) value = "--";

        // --- 2. Configurar Título e Icono según el TIPO ---
        switch (type) {
            case TYPE_CO2:
                pollutantTitle = "Dióxido de Carbono (CO₂)";
                pollutantIconRes = R.drawable.ic_co2;
                break;
            case TYPE_PM25:
                pollutantTitle = "Material Particulado (PM2.5)";
                pollutantIconRes = R.drawable.ic_pm; // Asegúrate de tener ic_pm en drawable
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

        // --- 3. Configurar Colores y Textos de ESTADO ---
        int fondoColorRes;
        int textoIconoColorRes;
        String tituloNivel;
        String explicacion;
        String acciones;



        switch (status.toUpperCase()) {
            case "MODERADO":
                fondoColorRes = R.color.aire_moderado_fondo;
                textoIconoColorRes = R.color.aire_moderado_texto_icono;
                tituloNivel = "Nivel: Moderado";
                acciones = "• Reducir actividad física intensa al aire libre.\n• Considerar ventilar espacios cerrados.";
                explicacion = "El nivel es moderado. Puede afectar a grupos sensibles.";
                break;

            case "MALO":
                fondoColorRes = R.color.aire_malo_fondo;
                textoIconoColorRes = R.color.aire_malo_texto_icono;
                tituloNivel = "Nivel: Malo";
                acciones = "• ¡Ventilar inmediatamente!\n• Evitar la permanencia prolongada en esta área.\n• Usar purificadores de aire si están disponibles.";
                explicacion = "El nivel es malo. La calidad del aire es perjudicial para la salud.";
                break;

            case "BUENO":
            default:
                fondoColorRes = R.color.aire_bueno_fondo;
                textoIconoColorRes = R.color.aire_bueno_texto_icono;
                tituloNivel = "Nivel: Bueno";
                acciones = "• No se requieren acciones especiales.\n• Mantener la ventilación regular.";
                explicacion = "El nivel es bueno. La calidad del ambiente es óptima.";
                break;
        }


        int colorFondo = ContextCompat.getColor(this, fondoColorRes);
        int colorTextoIcono = ContextCompat.getColor(this, textoIconoColorRes);

        // Aplicar a la Tarjeta Principal (Banner de Estado)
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
        // Manejar el botón de retroceso del Toolbar
        onBackPressed();
        return true;
    }
}
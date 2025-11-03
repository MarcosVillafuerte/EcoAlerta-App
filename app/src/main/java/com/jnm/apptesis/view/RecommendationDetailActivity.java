// AppTesis/app/src/main/java/com/jnm/apptesis/view/RecommendationDetailActivity.java
package com.jnm.apptesis.view;

// --- Importaciones Necesarias ---
import android.content.Intent;
import android.content.res.ColorStateList; // Para tintar iconos
import android.net.Uri;
import android.os.Bundle;
import android.view.MenuItem; // Para la flecha de atrás
import android.view.View; // Para View.VISIBLE / GONE
import android.widget.Toast; // Para mensajes
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat; // Para obtener colores
import com.jnm.apptesis.R;
// Asegúrate que el paquete de tu Binding sea correcto
import com.jnm.apptesis.databinding.ActivityRecommendationDetailBinding;
import java.util.Locale; // Para formatear números

public class RecommendationDetailActivity extends AppCompatActivity {

    private ActivityRecommendationDetailBinding binding; // Variable para ViewBinding

    // --- Constantes para Comunicación entre Activity/Fragment ---
    // Deben ser PÚBLICAS para que Co.java pueda usarlas
    public static final String EXTRA_PARAM_TYPE = "EXTRA_PARAM_TYPE"; // Qué contaminante es
    public static final String EXTRA_VALUE = "EXTRA_VALUE";       // El valor numérico

    // --- Tipos de Contaminantes (puedes añadir más) ---
    public static final String TYPE_CO2 = "CO2";
    public static final String TYPE_PM = "PM"; // Ejemplo para futuro
    public static final String TYPE_TEMP_HUM = "TEMP_HUM"; // Ejemplo para futuro

    // --- URLs para Enlaces Externos ---
    private final String URL_MINAM = "https://www.gob.pe/minam"; // Puedes buscar una URL más específica
    private final String URL_EPA_CO2 = "https://www.epa.gov/indoor-air-quality-iaq/carbon-dioxide-co2-your-home";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Inflar el layout usando View Binding
        binding = ActivityRecommendationDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // --- Configurar Toolbar ---
        // Usa el ID del nuevo layout (verifica que sea toolbar_recommendation)
        Toolbar toolbar = binding.toolbarRecommendation;
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true); // Mostrar flecha atrás
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }
        // El manejo de la flecha se hace en onOptionsItemSelected

        // --- Recibir Datos del Intent ---
        String paramType = getIntent().getStringExtra(EXTRA_PARAM_TYPE);
        // Usamos -1f como valor inválido por defecto para detectar si se recibió un valor
        float value = getIntent().getFloatExtra(EXTRA_VALUE, -1f);

        // --- Mostrar la Información Correcta ---
        if (paramType != null && value != -1f) {
            // Establecer título del contaminante (usando tu ID original tv_pollutant_title)
            binding.tvPollutantTitle.setText("Contaminante: " + getPollutantDisplayName(paramType));

            // Decidir qué recomendación mostrar
            switch (paramType) {
                case TYPE_CO2:
                    getSupportActionBar().setTitle("Recomendación de CO2"); // Título de la Toolbar
                    displayCo2Recommendation(value); // Rellenar la UI con datos de CO2
                    setupCo2Links(); // Activar los botones de enlace
                    break;
                case TYPE_PM:
                    getSupportActionBar().setTitle("Recomendación de PM");
                    // Aquí llamarías a displayPmRecommendation(value) cuando la implementes
                    displayComingSoon("PM"); // Mostrar mensaje temporal
                    break;
                case TYPE_TEMP_HUM:
                    getSupportActionBar().setTitle("Recomendación Temp./Humedad");
                    // Aquí llamarías a displayTempHumRecommendation(value) cuando la implementes
                    displayComingSoon("Temperatura y Humedad"); // Mostrar mensaje temporal
                    break;
                default:
                    // Si se recibe un tipo no reconocido
                    getSupportActionBar().setTitle("Recomendaciones");
                    displayError("Tipo de parámetro desconocido: " + paramType);
                    break;
            }
        } else {
            // Error: No se recibieron datos válidos en el Intent
            getSupportActionBar().setTitle("Error");
            binding.tvPollutantTitle.setText("Contaminante: Desconocido");
            displayError("No se recibió información válida para mostrar.");
        }
    }

    /**
     * Configura los botones de enlace ("Más Información") para CO2.
     * Los hace visibles y les asigna la acción de abrir la URL.
     */
    private void setupCo2Links() {
        binding.btnLinkMinam.setVisibility(View.VISIBLE);
        binding.btnLinkEpa.setVisibility(View.VISIBLE);
        binding.btnLinkMinam.setOnClickListener(v -> openUrl(URL_MINAM));
        binding.btnLinkEpa.setOnClickListener(v -> openUrl(URL_EPA_CO2));
    }

    /**
     * Intenta abrir una URL en el navegador web.
     * Muestra un Toast si ocurre un error.
     */
    private void openUrl(String url) {
        try {
            Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            startActivity(browserIntent);
        } catch (Exception e) {
            Toast.makeText(this, "No se pudo abrir el enlace. Verifica tu conexión o navegador.", Toast.LENGTH_LONG).show();
        }
    }

    /**
     * Rellena toda la interfaz de usuario con la información específica para CO2,
     * aplicando colores y textos según el nivel.
     */
    private void displayCo2Recommendation(float co2) {
        int fondoColorRes;      // Recurso de color para el fondo de la tarjeta visual
        int textoIconoColorRes; // Recurso de color para texto e icono en la tarjeta visual
        String tituloNivel;     // Texto principal (ej. "Nivel: Bueno")
        String estadoTexto;     // Texto corto para el estado (ej. "Bueno")
        String accionInmediata; // Texto para la sección "Acciones Inmediatas"
        String explicacion;     // Texto para la sección "Qué significa"

        // --- Determinar Nivel, Colores y Textos basado en el valor de CO2 ---
        if (co2 <= 800) { // Nivel Bueno
            tituloNivel = "Nivel: Bueno";
            estadoTexto = "Bueno";
            accionInmediata = "• ¡Todo en orden! La calidad del aire es óptima y saludable.";
            explicacion = "Los niveles de CO2 están en un rango ideal, similar al aire exterior fresco. No se requiere ninguna acción.";
            fondoColorRes = R.color.aire_bueno_fondo;
            textoIconoColorRes = R.color.aire_bueno_texto_icono;
        } else if (co2 <= 1500) { // Nivel Moderado
            tituloNivel = "Nivel: Moderado";
            estadoTexto = "Moderado";
            // Usamos \n para saltos de línea dentro del mismo string
            accionInmediata = "• ¡Hora de ventilar!\n• Abre una ventana o puerta durante 10-15 minutos para renovar el aire.";
            explicacion = "Los niveles de CO2 están aumentando. Esto puede empezar a causar somnolencia o falta de concentración. Una ventilación simple solucionará el problema.";
            fondoColorRes = R.color.aire_moderado_fondo;
            textoIconoColorRes = R.color.aire_moderado_texto_icono;
        } else { // Nivel Alto (Malo)
            tituloNivel = "Nivel: Alto";
            estadoTexto = "Malo";
            accionInmediata = "• ¡Ventilación Urgente!\n• Abre múltiples ventanas y puertas para crear una corriente de aire.\n• Si es posible, sal de la habitación temporalmente.";
            explicacion = "La calidad del aire es deficiente. Niveles tan altos pueden causar dolores de cabeza, fatiga y reducir significativamente la función cognitiva. Ventila la estancia de inmediato.";
            fondoColorRes = R.color.aire_malo_fondo;
            textoIconoColorRes = R.color.aire_malo_texto_icono;
        }

        // --- Aplicar los cambios a la UI usando ViewBinding ---
        int colorFondo = ContextCompat.getColor(this, fondoColorRes);
        int colorTextoIcono = ContextCompat.getColor(this, textoIconoColorRes);

        // 1. Tarjeta de Estado Visual (IDs del NUEVO layout)
        binding.layoutEstadoDetalle.setBackgroundColor(colorFondo);
        binding.tvNivelTituloDetalle.setText(tituloNivel);
        binding.tvNivelTituloDetalle.setTextColor(colorTextoIcono);
        binding.ivIconoDetalle.setImageResource(R.drawable.ic_co2); // Usar tu icono
        binding.ivIconoDetalle.setImageTintList(ColorStateList.valueOf(colorTextoIcono)); // Aplicar color
        binding.ivIconoDetalle.setVisibility(View.VISIBLE); // Asegurar que sea visible
        // Usamos tu ID original tv_current_value_detail para mostrar el valor
        binding.tvCurrentValueDetail.setText(String.format(Locale.getDefault(), "%.0f ppm", co2));
        binding.tvCurrentValueDetail.setTextColor(colorTextoIcono);
        binding.tvCurrentValueDetail.setVisibility(View.VISIBLE); // Asegurar que sea visible

        // 2. Texto de Estado corto (tu ID original tv_status_text_detail)
        binding.tvStatusTextDetail.setText("(" + estadoTexto + ")");
        binding.tvStatusTextDetail.setVisibility(View.VISIBLE); // Asegurar que sea visible

        // 3. Textos de Acciones y Explicación (IDs del NUEVO layout)
        binding.tvAccionInmediata.setText(accionInmediata); // Poner texto de acciones
        binding.tvExplicacion.setText(explicacion);         // Poner texto de explicación
    }

    /** Muestra un mensaje indicando que la sección no está lista */
    private void displayComingSoon(String sectionName) {
        // Tarjeta Visual
        binding.layoutEstadoDetalle.setBackgroundColor(ContextCompat.getColor(this, android.R.color.darker_gray));
        binding.tvNivelTituloDetalle.setText("Próximamente");
        binding.tvNivelTituloDetalle.setTextColor(ContextCompat.getColor(this, android.R.color.white));
        binding.ivIconoDetalle.setVisibility(View.GONE); // Ocultar icono
        binding.tvCurrentValueDetail.setVisibility(View.GONE); // Ocultar valor
        // Estado corto
        binding.tvStatusTextDetail.setVisibility(View.GONE);
        // Textos principales
        binding.tvAccionInmediata.setText("Vuelve pronto para más información.");
        binding.tvExplicacion.setText("Las recomendaciones para " + sectionName + " aún no están implementadas.");
        // Ocultar botones de enlace
        binding.btnLinkMinam.setVisibility(View.GONE);
        binding.btnLinkEpa.setVisibility(View.GONE);
    }

    /** Muestra un mensaje de error genérico en la UI */
    private void displayError(String message) {
        // Tarjeta Visual
        binding.layoutEstadoDetalle.setBackgroundColor(ContextCompat.getColor(this, R.color.color_error_fondo)); // Usar color de error
        binding.tvNivelTituloDetalle.setText("Error");
        binding.tvNivelTituloDetalle.setTextColor(ContextCompat.getColor(this, R.color.color_error_texto));
        binding.ivIconoDetalle.setVisibility(View.GONE);
        binding.tvCurrentValueDetail.setVisibility(View.GONE);
        // Estado corto
        binding.tvStatusTextDetail.setVisibility(View.GONE);
        // Textos principales
        binding.tvAccionInmediata.setText("No se puede mostrar la recomendación en este momento.");
        binding.tvExplicacion.setText(message); // Mostrar el mensaje de error aquí
        // Ocultar botones de enlace
        binding.btnLinkMinam.setVisibility(View.GONE);
        binding.btnLinkEpa.setVisibility(View.GONE);
    }

    // --- Funciones Helper ---

    // Traduce el tipo de contaminante a un nombre legible
    private String getPollutantDisplayName(String type) {
        if (TYPE_CO2.equals(type)) return "CO₂";
        if (TYPE_PM.equals(type)) return "Material Particulado (PM)";
        if (TYPE_TEMP_HUM.equals(type)) return "Temperatura y Humedad";
        return type != null ? type : "Desconocido";
    }

    // Ya no necesitas las otras funciones get... porque la lógica está en displayCo2Recommendation


    // --- Manejo del botón Atrás de la Toolbar ---
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        // android.R.id.home es el ID estándar del botón de atrás/up
        if (item.getItemId() == android.R.id.home) {
            onBackPressed(); // Simula presionar el botón de atrás del sistema
            return true;     // Indica que hemos manejado el evento
        }
        return super.onOptionsItemSelected(item);
    }

    // El método onSupportNavigateUp() ya no es estrictamente necesario si usas onOptionsItemSelected

    // Asegúrate de tener este archivo y dimensión: res/values/dimens.xml
    // <dimen name="action_item_margin_bottom">8dp</dimen>
    // Aunque ya no lo usamos directamente, es buena práctica mantenerlo.
}
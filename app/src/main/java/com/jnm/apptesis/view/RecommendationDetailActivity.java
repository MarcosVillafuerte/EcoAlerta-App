package com.jnm.apptesis.view;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.jnm.apptesis.R;

public class RecommendationDetailActivity extends AppCompatActivity {

    public static final String EXTRA_LEVEL = "extra_level";

    private TextView tvTitle, tvDescription, tvActions;
    private Button btnMoreInfo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_recommendation_detail);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        tvTitle = findViewById(R.id.tv_detail_title);
        tvDescription = findViewById(R.id.tv_detail_description);
        tvActions = findViewById(R.id.tv_detail_actions);
        btnMoreInfo = findViewById(R.id.btn_more_info);

        String level = getIntent().getStringExtra(EXTRA_LEVEL);
        populateContent(level);
    }

    private void populateContent(String level) {
        if (level == null) level = "default";

        switch (level) {
            case "high":
                tvTitle.setText("Nivel de CO₂: Alto ( > 2000 ppm)");
                tvDescription.setText("La calidad del aire es deficiente. La exposición prolongada puede causar fatiga, dolores de cabeza y pérdida de concentración.");
                tvActions.setText("• Ventile inmediatamente abriendo puertas y ventanas.\n• Active sistemas de ventilación mecánica si están disponibles.\n• Reduzca la ocupación de la sala temporalmente.");
                btnMoreInfo.setOnClickListener(v -> openUrl("https://espanol.epa.gov/la-energia-y-el-medioambiente/emisiones-de-dioxido-de-carbono"));
                break;
            case "medium":
                tvTitle.setText("Nivel de CO₂: Moderado (1000 - 2000 ppm)");
                tvDescription.setText("Indica una ventilación inadecuada. Pueden aparecer quejas de somnolencia o aire viciado.");
                tvActions.setText("• Se recomienda aumentar la ventilación.\n• Revise si los filtros de aire están limpios.\n• Considere programar descansos al aire libre.");
                btnMoreInfo.setOnClickListener(v -> openUrl("https://www.atsdr.cdc.gov/es/phs/es_phs201.html"));
                break;
            default: // "low" or default
                tvTitle.setText("Nivel de CO₂: Óptimo ( < 1000 ppm)");
                tvDescription.setText("La calidad del aire es buena, indicando una ventilación adecuada para la ocupación actual.");
                tvActions.setText("• Mantenga las buenas prácticas de ventilación.\n• Monitoree los niveles si la ocupación del espacio aumenta.\n• ¡Siga así!");
                btnMoreInfo.setText("Más sobre Calidad del Aire (OMS)");
                btnMoreInfo.setOnClickListener(v -> openUrl("https://www.who.int/es/news-room/fact-sheets/detail/ambient-(outdoor)-air-quality-and-health"));
                break;
        }
    }

    private void openUrl(String url) {
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setData(Uri.parse(url));
        startActivity(intent);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }


}
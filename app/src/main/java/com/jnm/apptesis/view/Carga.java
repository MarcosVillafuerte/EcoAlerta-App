// AppTesis/app/src/main/java/com/jnm/apptesis/ui/CargaActivity.java

package com.jnm.apptesis.view; // Asegúrate de que el paquete sea el correcto

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.jnm.apptesis.MainActivity;
import com.jnm.apptesis.R;

public class Carga extends AppCompatActivity {

    private static final int SPLASH_DURATION = 2500; // Duración total en milisegundos

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_carga);

        // Ocultar la barra de acción para una experiencia de pantalla completa
        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        // Cargar animación
        Animation fadeIn = AnimationUtils.loadAnimation(this, R.anim.fade_in);

        // Referenciar vistas del layout
        ImageView logo = findViewById(R.id.iv_logo);
        TextView appName = findViewById(R.id.tv_app_name);
        TextView subtitle = findViewById(R.id.tv_subtitle);

        // Aplicar animación a las vistas
        logo.startAnimation(fadeIn);
        appName.startAnimation(fadeIn);
        subtitle.startAnimation(fadeIn);

        // Iniciar la transición a MainActivity después de la duración definida
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            Intent intent = new Intent(Carga.this, MainActivity.class);
            startActivity(intent);
            finish(); // Cierra esta actividad para que el usuario no pueda volver a ella
        }, SPLASH_DURATION);
    }
}
package com.jnm.apptesis.view;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.jnm.apptesis.MainActivity;
import com.jnm.apptesis.databinding.ActivityCargaBinding;

public class Carga extends AppCompatActivity {

    private ActivityCargaBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCargaBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setupClickListeners();
    }

    private void setupClickListeners() {
        binding.Comenzar.setOnClickListener(v -> navigateToMain());
        binding.OTRO.setOnClickListener(v -> navigateToMain());
    }

    private void navigateToMain() {
        Intent intent = new Intent(this, MainActivity.class);
        startActivity(intent);
        finish(); // Importante para que no pueda volver atrás
    }
}
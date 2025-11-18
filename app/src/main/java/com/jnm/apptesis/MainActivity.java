package com.jnm.apptesis;

import android.os.Bundle;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.navigation.NavigationView;
import com.jnm.apptesis.databinding.ActivityMainBinding;
import com.jnm.apptesis.model.DataRepository; // Asegúrate de tener esta clase creada
import com.jnm.apptesis.model.SensorData;
import com.jnm.apptesis.view.fragments.Co;
import com.jnm.apptesis.view.fragments.Inicio;
import com.jnm.apptesis.view.fragments.Pm;
import com.jnm.apptesis.view.fragments.TempH;

import java.util.ArrayList;

public class MainActivity extends AppCompatActivity implements NavigationView.OnNavigationItemSelectedListener {

    private ActivityMainBinding binding;
    // Variable para mantener la lista de datos disponible para los fragmentos
    private ArrayList<SensorData> fullSensorDataList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Configuración de ViewBinding
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Configurar la Toolbar
        setSupportActionBar(binding.includeToolbar.toolbar);

        // ----------------------------------------------------------------
        // SOLUCIÓN AL CRASH Y CARGA OFFLINE:
        // Recuperamos los datos desde el Repositorio (Memoria RAM)
        // Esto funciona tanto si vinieron de Internet como si vinieron del Caché
        // ----------------------------------------------------------------
        fullSensorDataList = DataRepository.getInstance().getSensorData();

        // Verificación de seguridad por si la lista está vacía
        if (fullSensorDataList == null || fullSensorDataList.isEmpty()) {
            Toast.makeText(this, "No hay datos cargados.", Toast.LENGTH_SHORT).show();
            fullSensorDataList = new ArrayList<>();
        } else {
            // Opcional: Mensaje para confirmar que cargó (puedes borrarlo luego)
            // Toast.makeText(this, "Datos cargados: " + fullSensorDataList.size(), Toast.LENGTH_SHORT).show();
        }

        // Configurar el menú lateral (Navigation Drawer)
        setupNavigationDrawer();

        // Configurar el botón de atrás
        setupBackPressHandler();

        // Cargar el fragmento de Inicio por defecto si es la primera vez
        if (savedInstanceState == null) {
            navigateToFragment(new Inicio());
            binding.navView.setCheckedItem(R.id.nav_inicio);
        }
    }

    private void setupNavigationDrawer() {
        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this,
                binding.drawerLayout,
                binding.includeToolbar.toolbar,
                R.string.navigation_drawer_open,
                R.string.navigation_drawer_close
        );
        binding.drawerLayout.addDrawerListener(toggle);
        toggle.syncState();

        binding.navView.setNavigationItemSelectedListener(this);
    }

    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        Fragment selectedFragment = null;

        int itemId = item.getItemId();
        if (itemId == R.id.nav_inicio) {
            selectedFragment = new Inicio();
        } else if (itemId == R.id.nav_co) {
            selectedFragment = new Co();
        } else if (itemId == R.id.nav_pm) {
            selectedFragment = new Pm();
        } else if (itemId == R.id.nav_temp_h) {
            selectedFragment = new TempH();
        }

        if (selectedFragment != null) {
            navigateToFragment(selectedFragment);
        }

        binding.drawerLayout.closeDrawer(GravityCompat.START);
        return true;
    }

    private void navigateToFragment(Fragment fragment) {

        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .commit();
    }

    private void setupBackPressHandler() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (binding.drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    binding.drawerLayout.closeDrawer(GravityCompat.START);
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });
    }
}
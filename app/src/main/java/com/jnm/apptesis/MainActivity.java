package com.jnm.apptesis;

import android.os.Bundle;
import android.view.MenuItem;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.navigation.NavigationView;
import com.jnm.apptesis.databinding.ActivityMainBinding;
import com.jnm.apptesis.model.SensorData; // AÑADIR IMPORT
import com.jnm.apptesis.view.fragments.Co;
import com.jnm.apptesis.view.fragments.Inicio;
import com.jnm.apptesis.view.fragments.Pm;
import com.jnm.apptesis.view.fragments.TempH;

import java.util.ArrayList; // AÑADIR IMPORT

// Usamos NavigationView.OnNavigationItemSelectedListener para escuchar los clics en el menú
public class MainActivity extends AppCompatActivity implements NavigationView.OnNavigationItemSelectedListener {

    // ViewBinding para acceder a las vistas de forma segura y eficiente
    private ActivityMainBinding binding;

    // 1. AÑADIR VARIABLE PARA GUARDAR LOS DATOS
    private ArrayList<SensorData> fullSensorDataList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Inflamos y establecemos el layout usando ViewBinding
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Configuramos la barra de herramientas (Toolbar)
        setSupportActionBar(binding.includeToolbar.toolbar);

        // 2. RECIBIR LA LISTA DE DATOS DE CARGA.JAVA
        if (getIntent().hasExtra("fullSensorDataList")) {
            fullSensorDataList = (ArrayList<SensorData>) getIntent().getSerializableExtra("fullSensorDataList");
        } else {
            fullSensorDataList = new ArrayList<>(); // Iniciar vacía si algo falló
        }

        // Configuramos el menú deslizante (Navigation Drawer)
        setupNavigationDrawer();

        // Manejador para el botón de retroceso
        setupBackPressHandler();

        // Si es la primera vez que se crea la actividad, cargamos el fragmento de Inicio
        if (savedInstanceState == null) {
            navigateToFragment(new Inicio());
            binding.navView.setCheckedItem(R.id.nav_inicio); // Marca 'Inicio' como seleccionado
        }
    }

    private void setupNavigationDrawer() {
        // El ActionBarDrawerToggle conecta el DrawerLayout con la Toolbar (crea el ícono de hamburguesa)
        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this,
                binding.drawerLayout,
                binding.includeToolbar.toolbar,
                R.string.navigation_drawer_open,
                R.string.navigation_drawer_close
        );
        binding.drawerLayout.addDrawerListener(toggle);
        toggle.syncState();

        // Establecemos esta clase como el listener para los clics en los ítems del menú
        binding.navView.setNavigationItemSelectedListener(this);
    }

    /**
     * Este método se llama automáticamente cuando se hace clic en un ítem del menú,
     * ya que implementamos la interfaz OnNavigationItemSelectedListener.
     */
    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        Fragment selectedFragment = null;

        // Determinamos qué fragmento cargar según el ítem presionado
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

        // Si se seleccionó un fragmento válido, lo mostramos
        if (selectedFragment != null) {
            navigateToFragment(selectedFragment);
        }

        // Cerramos el menú deslizante después de la selección
        binding.drawerLayout.closeDrawer(GravityCompat.START);
        return true;
    }

    // 3. MÉTODO MODIFICADO PARA PASAR LOS DATOS
    private void navigateToFragment(Fragment fragment) {
        // Crear un "paquete" (Bundle) para enviar los datos
        Bundle bundle = new Bundle();
        bundle.putSerializable("fullSensorDataList", fullSensorDataList);
        fragment.setArguments(bundle); // Asignar el paquete al fragmento

        // Continuar con la transacción
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, fragment) // El FrameLayout donde se muestran los fragmentos
                .commit();
    }

    // Manejador moderno y recomendado para el botón de retroceso
    private void setupBackPressHandler() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                // Si el menú está abierto, lo cerramos. Si no, la app se comporta como siempre.
                if (binding.drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    binding.drawerLayout.closeDrawer(GravityCompat.START);
                } else {
                    // Si no está abierto, desactivamos este callback y dejamos que el sistema maneje el back press
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });
    }
}
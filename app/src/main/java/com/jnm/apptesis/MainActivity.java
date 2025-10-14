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
import com.jnm.apptesis.fragmentoMenu.Co;
import com.jnm.apptesis.fragmentoMenu.Inicio;
import com.jnm.apptesis.fragmentoMenu.Pm;
import com.jnm.apptesis.fragmentoMenu.TempH;

public class MainActivity extends AppCompatActivity implements NavigationView.OnNavigationItemSelectedListener {

    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setupToolbar();
        setupNavigationDrawer();
        setupBackPressHandler();

        if (savedInstanceState == null) {
            navigateToFragment(new Inicio());
            binding.navViewA.setCheckedItem(R.id.Inicio);
        }
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toobarA);
    }

    private void setupNavigationDrawer() {
        binding.navViewA.setNavigationItemSelectedListener(this);
        binding.navViewA.setItemIconTintList(null);

        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this, binding.drawerLayoutA, binding.toobarA,
                R.string.navigation_drawer_open, R.string.navigation_drawer_close);
        binding.drawerLayoutA.addDrawerListener(toggle);
        toggle.syncState();
    }

    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        int itemId = item.getItemId();

        Fragment fragment = null;
        if (itemId == R.id.Inicio) {
            fragment = new Inicio();
        } else if (itemId == R.id.Co) {
            fragment = new Co();
        } else if (itemId == R.id.Pm) {
            fragment = new Pm();
        } else if (itemId == R.id.TempH) {
            fragment = new TempH();
        }

        if (fragment != null) {
            navigateToFragment(fragment);
        }

        binding.drawerLayoutA.closeDrawer(GravityCompat.START);
        return true;
    }
    private void setupBackPressHandler() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (binding.drawerLayoutA.isDrawerOpen(GravityCompat.START)) {
                    binding.drawerLayoutA.closeDrawer(GravityCompat.START);
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });
    }

    public void navigateToFragment(Fragment fragment) {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_containerA, fragment)
                .commit();
    }


}
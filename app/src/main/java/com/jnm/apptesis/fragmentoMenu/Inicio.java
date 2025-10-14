package com.jnm.apptesis.fragmentoMenu;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.jnm.apptesis.MainActivity;
import com.jnm.apptesis.R;
import com.jnm.apptesis.databinding.FragmentInicioBinding;

public class Inicio extends Fragment {

    private FragmentInicioBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentInicioBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        setupClickListeners();
    }

    private void setupClickListeners() {
        binding.cardCo2Detail.setOnClickListener(v -> navigateToCo());
        binding.cardPmDetail.setOnClickListener(v -> navigateToPm());
        binding.cardTempHumidityDetail.setOnClickListener(v -> navigateToTempH());
    }

    private void navigateToCo() {
        ((MainActivity) requireActivity()).navigateToFragment(new Co());
    }

    private void navigateToPm() {
        ((MainActivity) requireActivity()).navigateToFragment(new Pm());
    }

    private void navigateToTempH() {
        ((MainActivity) requireActivity()).navigateToFragment(new TempH());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
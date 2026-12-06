package com.learntospell.myapplication;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RadioGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class MenuFragment extends Fragment {

    private TextInputLayout tilNamaPemain;
    private TextInputEditText etNamaPemain;
    private RadioGroup radioGroupLevel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_menu, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tilNamaPemain = view.findViewById(R.id.tilNamaPemain);
        etNamaPemain = view.findViewById(R.id.etNamaPemain);
        radioGroupLevel = view.findViewById(R.id.radioGroupLevel);
        MaterialButton btnMulaiKuis = view.findViewById(R.id.btnMulaiKuis);
        MaterialButton btnAboutPermainan = view.findViewById(R.id.btnAboutPermainan);

        btnMulaiKuis.setOnClickListener(v -> {
            String namaInput = etNamaPemain.getText() != null
                    ? etNamaPemain.getText().toString().trim()
                    : "";

            if (TextUtils.isEmpty(namaInput)) {
                tilNamaPemain.setError("Nama pemain wajib diisi");
                etNamaPemain.requestFocus();
                return;
            }
            tilNamaPemain.setError(null);

            String level = "Easy";
            int checkedId = radioGroupLevel.getCheckedRadioButtonId();
            if (checkedId == R.id.radioMedium) {
                level = "Medium";
            } else if (checkedId == R.id.radioDifficult) {
                level = "Difficult";
            }

            Bundle bundle = new Bundle();
            bundle.putString("KEY_LEVEL", level);
            bundle.putString("KEY_NAMA", namaInput);

            Navigation.findNavController(v)
                    .navigate(R.id.action_menuFragment_to_quizFragment, bundle);
        });

        btnAboutPermainan.setOnClickListener(v ->
                new AboutBottomSheet().show(getParentFragmentManager(), "AboutBottomSheet")
        );
    }
}
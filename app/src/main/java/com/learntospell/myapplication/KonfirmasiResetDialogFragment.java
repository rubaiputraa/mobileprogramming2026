package com.learntospell.myapplication;

import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class KonfirmasiResetDialogFragment extends DialogFragment {

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle saveInstanceState){
        return new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Reset Data Rekor")
                .setMessage("Apakah anda yakin ingin menghapus seluruh rekor skor, nama pemain, catatan waktu dan daftar peringkat?")
                .setNegativeButton("Batal", (dialog, which) -> dismiss())
                .setPositiveButton("Reset", (dialog, which) -> {
                    SharedPreferences prefs = requireContext()
                            .getSharedPreferences("PREF_SKOR_TERBAIK", Context.MODE_PRIVATE);
                    prefs.edit().clear().apply();

                    Bundle result = new Bundle();
                    result.putBoolean("IS_RESET", true);
                    getParentFragmentManager().setFragmentResult("REQUEST_RESET_DATA", result);

                    Toast.makeText(requireContext(), "Seluruh data rekor berasil direset!", Toast.LENGTH_SHORT).show();
                }).create();
    }
}

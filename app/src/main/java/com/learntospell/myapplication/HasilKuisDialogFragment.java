package com.learntospell.myapplication;

import android.app.Dialog;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class HasilKuisDialogFragment extends DialogFragment {

    public static final String REQUEST_KEY = "REQUEST_HASIL_KUIS";
    public static final String KEY_AKSI = "KEY_AKSI";
    public static final String AKSI_MAIN_LAGI = "AKSI_MAIN_LAGI";
    public static final String AKSI_MENU = "AKSI_MENU";

    private static final String ARG_LEVEL = "ARG_LEVEL";
    private static final String ARG_NAMA = "ARG_NAMA";
    private static final String ARG_BENAR = "ARG_BENAR";
    private static final String ARG_SALAH = "ARG_SALAH";
    private static final String ARG_TOTAL = "ARG_TOTAL";
    private static final String ARG_WAKTU = "ARG_WAKTU";

    public static HasilKuisDialogFragment newInstance(String level, String nama, int benar,
                                                      int salah, int total, int waktuDetik) {
        HasilKuisDialogFragment fragment = new HasilKuisDialogFragment();
        Bundle args = new Bundle();
        args.putString(ARG_LEVEL, level);
        args.putString(ARG_NAMA, nama);
        args.putInt(ARG_BENAR, benar);
        args.putInt(ARG_SALAH, salah);
        args.putInt(ARG_TOTAL, total);
        args.putInt(ARG_WAKTU, waktuDetik);
        fragment.setArguments(args);
        fragment.setCancelable(false);
        return fragment;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        Bundle args = getArguments() != null ? getArguments() : new Bundle();
        String level = args.getString(ARG_LEVEL, "Easy");
        String nama = args.getString(ARG_NAMA, "Anonim");
        int benar = args.getInt(ARG_BENAR, 0);
        int salah = args.getInt(ARG_SALAH, 0);
        int total = args.getInt(ARG_TOTAL, 5);
        int waktuDetik = args.getInt(ARG_WAKTU, 0);
        int skorAkhir = total > 0 ? (benar * 100 / total) : 0;

        String pesan = "Pemain: " + nama
                + "\nLevel: " + level
                + "\nSkor Akhir: " + skorAkhir
                + "\nBenar: " + benar + " | Salah: " + salah
                + "\nWaktu Pengerjaan: " + waktuDetik + " detik";

        return new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Hasil Kuis Selesai")
                .setMessage(pesan)
                .setPositiveButton("Main Lagi", (dialog, which) -> kirimAksi(AKSI_MAIN_LAGI))
                .setNegativeButton("Ke Menu Utama", (dialog, which) -> kirimAksi(AKSI_MENU))
                .create();
    }

    private void kirimAksi(String aksi) {
        Bundle result = new Bundle();
        result.putString(KEY_AKSI, aksi);
        getParentFragmentManager().setFragmentResult(REQUEST_KEY, result);
    }
}
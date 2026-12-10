package com.learntospell.myapplication;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

public class SkorTerbaikFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_skor_terbaik, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Button btnReset = view.findViewById(R.id.btnReset);

        muatSemuaLeaderboard(view);

        getParentFragmentManager().setFragmentResultListener(
                "REQUEST_RESET_DATA",
                getViewLifecycleOwner(),
                (requestKey, result) -> {
                    if (result.getBoolean("IS_RESET", false)) {
                        hapusSemuaDataLeaderboard();
                    }
                }
        );

        btnReset.setOnClickListener(v -> {
            new KonfirmasiResetDialogFragment().show(getParentFragmentManager(), "KonfirmasiReset");
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        if (getView() != null) {
            muatSemuaLeaderboard(getView());
        }
    }

    private void muatSemuaLeaderboard(View view) {
        SharedPreferences prefs = requireContext()
                .getSharedPreferences("PREF_SKOR_TERBAIK", Context.MODE_PRIVATE);

        // 1. Level Easy
        tampilkanRankingLevel(
                prefs,
                "EASY",
                new TextView[]{view.findViewById(R.id.tvNamaEasy1), view.findViewById(R.id.tvNamaEasy2), view.findViewById(R.id.tvNamaEasy3)},
                new TextView[]{view.findViewById(R.id.tvSkorEasy1), view.findViewById(R.id.tvSkorEasy2), view.findViewById(R.id.tvSkorEasy3)},
                new TextView[]{view.findViewById(R.id.tvWaktuEasy1), view.findViewById(R.id.tvWaktuEasy2), view.findViewById(R.id.tvWaktuEasy3)}
        );

        // 2. Level Medium
        tampilkanRankingLevel(
                prefs,
                "MEDIUM",
                new TextView[]{view.findViewById(R.id.tvNamaMedium1), view.findViewById(R.id.tvNamaMedium2), view.findViewById(R.id.tvNamaMedium3)},
                new TextView[]{view.findViewById(R.id.tvSkorMedium1), view.findViewById(R.id.tvSkorMedium2), view.findViewById(R.id.tvSkorMedium3)},
                new TextView[]{view.findViewById(R.id.tvWaktuMedium1), view.findViewById(R.id.tvWaktuMedium2), view.findViewById(R.id.tvWaktuMedium3)}
        );

        // 3. Level Difficult
        tampilkanRankingLevel(
                prefs,
                "DIFFICULT",
                new TextView[]{view.findViewById(R.id.tvNamaDifficult1), view.findViewById(R.id.tvNamaDifficult2), view.findViewById(R.id.tvNamaDifficult3)},
                new TextView[]{view.findViewById(R.id.tvSkorDifficult1), view.findViewById(R.id.tvSkorDifficult2), view.findViewById(R.id.tvSkorDifficult3)},
                new TextView[]{view.findViewById(R.id.tvWaktuDifficult1), view.findViewById(R.id.tvWaktuDifficult2), view.findViewById(R.id.tvWaktuDifficult3)}
        );
    }

    private void tampilkanRankingLevel(SharedPreferences prefs, String levelKey,
                                       TextView[] tvNama, TextView[] tvSkor, TextView[] tvWaktu) {
        for (int i = 0; i < 3; i++) {
            int rank = i + 1;
            String nama = prefs.getString("NAMA_" + levelKey + "_" + rank, "");
            int skor = prefs.getInt("SKOR_" + levelKey + "_" + rank, 0);
            long waktu = prefs.getLong("WAKTU_" + levelKey + "_" + rank, 0L);

            if (nama.isEmpty()) {
                tvNama[i].setText("Belum ada rekor");
                tvNama[i].setAlpha(0.5f);
                tvSkor[i].setText("-");
                tvWaktu[i].setText("-");
            } else {
                tvNama[i].setText(nama);
                tvNama[i].setAlpha(1.0f);
                tvSkor[i].setText(skor + "/5");
                tvWaktu[i].setText(waktu + " dtk");
            }
        }
    }

    private void hapusSemuaDataLeaderboard() {
        SharedPreferences prefs = requireContext()
                .getSharedPreferences("PREF_SKOR_TERBAIK", Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();

        String[] levels = {"EASY", "MEDIUM", "DIFFICULT"};
        for (String lvl : levels) {
            for (int rank = 1; rank <= 3; rank++) {
                editor.remove("NAMA_" + lvl + "_" + rank);
                editor.remove("SKOR_" + lvl + "_" + rank);
                editor.remove("WAKTU_" + lvl + "_" + rank);
            }
        }
        editor.remove("RIWAYAT_KATA");
        editor.apply();

        if (getView() != null) {
            muatSemuaLeaderboard(getView());
        }
    }
}
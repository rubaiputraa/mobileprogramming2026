package com.learntospell.myapplication;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Button;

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

//        public void muatDataSkorDanKosakata(){
//            SharedPreferences prefs = requireContext().getSharedPreferences("PREF_SKOR_TERBAIK", Context.MODE_PRIVATE);
//
//
//        tvRekorEasy.setText(formatTextRekor(prefs, "Easy", "EASY"));
//        tvRekorMedium.setText(formatTextRekor(prefs, "Medium", "MEDIUM"));
//        tvRekorDifficult.setText(formatTextRekor(prefs, "Difficult", "DIFFICULT"));
//
//        Set<String> rankingSet = prefs.getStringSet("RANKING_LOKAL", new HashSet<>());
//        ArrayList<String> listMentah = new ArrayList<>(rankingSet);
//
//        Collections.sort(listMentah, (a, b) -> {
//        String[] dataA = a.split("\\|");
//        String[] dataB = b.split("\\|");
//
//        int nilaiA = dataA.length > 0 ? Integer.parseInt(dataA[0]) : 0;
//        int nilaiB = dataB.length > 0 ? Integer.parseInt(dataB[0]) : 0;
//        if (nilaiB != nilaiA) {
//            return Integer.compare(nilaiB, nilaiA);
//        }
//
//        int waktuA = dataA.length > 1 ? Integer.parseInt(dataA[1]) : Integer.MAX_VALUE;
//        int waktuB = dataB.length > 1 ? Integer.parseInt(dataB[1]) : Integer.MAX_VALUE;
//        return Integer.compare(waktuA, waktuB);
//    });
//
//            ArrayList<String> daftarRanking = new ArrayList<>();
//            int batasMax = Math.min(listMentah.size(), 10);
//            for (int i = 0; i < batasMax; i++){
//                String[] bagian = listMentah.get(i).split("\\|");
//                String nilai = bagian.length > 0 ? bagian[0] : "0";
//                String waktu = bagian.length > 1 ? bagian[1] : "0";
//                String nama = bagian.length > 2 ? bagian[2] : "Anonim";
//                String level = bagian.length > 3 ? bagian[3] : "Easy";
//
//                daftarRanking.add("#" + (i + 1) + " " + nama + " (" + level + ") - Skor: " + nilai + " (" + waktu + " detik)");
//            }
//
//            if (daftarRanking.isEmpty()){
//                daftarRanking.add("Belum ada data peringkat");
//            }
//
//            ArrayAdapter<String> adapter = new ArrayAdapter<>(
//                    requireContext(),
//                    android.R.layout.simple_list_item_1,
//                    daftarRanking
//            );
//            listKosakata.setAdapter(adapter);
//        }

//        private String formatTextRekor(SharedPreferences prefs, String labelLevel, String suffixKey){
//            int skor = prefs.getInt("SKOR_" + suffixKey, 0);
//            if (skor == 0){
//                return labelLevel + ": Belum ada rekor";
//            }
//            String nama = prefs.getString("NAMA_" + suffixKey, "Anonim");
//            int waktu = prefs.getInt("WAKTU_" + suffixKey, 0);
//            return labelLevel + ": " + skor + " - oleh " + nama + " (" + waktu + " detik)";

//        SharedPreferences prefs = requireContext()
//                .getSharedPreferences("PREF_SKOR_TERBAIK", Context.MODE_PRIVATE);
//
//        int skorEasy = prefs.getInt("SKOR_EASY", 0);
//        int skorMedium = prefs.getInt("SKOR_MEDIUM", 0);
//        int skorDifficult = prefs.getInt("SKOR_DIFFICULT", 0);
//
//        tvRekorEasy.setText("Easy: " + skorEasy);
//        tvRekorMedium.setText("Medium: " + skorMedium);
//        tvRekorDifficult.setText("Difficult: " + skorDifficult);
//
//        Set<String> riwayatSet = prefs.getStringSet("RIWAYAT_KATA", new HashSet<>());
//        ArrayList<String> daftarKata = new ArrayList<>(riwayatSet);
//        if (daftarKata.isEmpty()) {
//            daftarKata.add("Belum ada riwayat kosakata");
//        }
//
//        ArrayAdapter<String> adapter = new ArrayAdapter<>(
//                requireContext(),
//                android.R.layout.simple_list_item_1,
//                daftarKata
//        );
//        listKosakata.setAdapter(adapter);
//

//    }

    private void muatSemuaLeaderboard(View view) {
        SharedPreferences prefs = requireContext().getSharedPreferences("PREF_SKOR_TERBAIK", Context.MODE_PRIVATE);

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

    private void tampilkanRankingLevel(SharedPreferences prefs, String levelKey, TextView[] tvNama, TextView[] tvSkor, TextView[] tvWaktu) {
        for (int i = 0; i < 3; i++) {
            int rank = i + 1;
            String nama = prefs.getString("NAMA_" + levelKey + "_" + rank, "");
            int skor = prefs.getInt("SKOR_" + levelKey + "_" + rank, 0);
            long waktu = prefs.getLong("WAKTU_" + levelKey + "_" + rank, 0);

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
        SharedPreferences prefs = requireContext().getSharedPreferences("PREF_SKOR_TERBAIK", Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();

        String[] levels = {"EASY", "MEDIUM", "DIFFICULT"};
        for (String lvl : levels) {
            for (int rank = 1; rank <= 3; rank++) {
                editor.remove("NAMA_" + lvl + "_" + rank);
                editor.remove("SKOR_" + lvl + "_" + rank);
                editor.remove("WAKTU_" + lvl + "_" + rank);
            }
        }
        editor.apply();

        // Segarkan tampilan langsung setelah reset
        if (getView() != null) {
            muatSemuaLeaderboard(getView());
        }
    }


}
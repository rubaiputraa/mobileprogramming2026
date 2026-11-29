package com.learntospell.myapplication;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Button;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.Collections;

public class SkorTerbaikFragment extends Fragment {

    private TextView tvRekorEasy, tvRekorMedium, tvRekorDifficult;
    private ListView listKosakata;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_skor_terbaik, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvRekorEasy = view.findViewById(R.id.tvRekorEasy);
        tvRekorMedium = view.findViewById(R.id.tvRekorMedium);
        tvRekorDifficult = view.findViewById(R.id.tvRekorDifficult);
        listKosakata = view.findViewById(R.id.listKosakata);

        Button btnReset = view.findViewById(R.id.btnReset);

        muatDataSkorDanKosakata();

        getParentFragmentManager().setFragmentResultListener(
                "REQUEST_RESET_DATA",
                getViewLifecycleOwner(),
                (requestKey, result) -> {
                    if (result.getBoolean("IS_RESET", false)) {
                        muatDataSkorDanKosakata();
                    }
                }
        );

        btnReset.setOnClickListener(v -> {
//            new KonfirmasiResetDialogFragment().show(getParentFragmentManager(), "KonfirmasiReset"); NYUSUL :D
        });
    }

        public void muatDataSkorDanKosakata(){
            SharedPreferences prefs = requireContext().getSharedPreferences("PREF_SKOR_TERBAIK", Context.MODE_PRIVATE);


        tvRekorEasy.setText(formatTextRekor(prefs, "Easy", "EASY"));
        tvRekorMedium.setText(formatTextRekor(prefs, "Medium", "MEDIUM"));
        tvRekorDifficult.setText(formatTextRekor(prefs, "Difficult", "DIFFICULT"));

        Set<String> rankingSet = prefs.getStringSet("RANKING_LOKAL", new HashSet<>());
        ArrayList<String> listMentah = new ArrayList<>(rankingSet);

        Collections.sort(listMentah, (a, b) -> {
        String[] dataA = a.split("\\|");
        String[] dataB = b.split("\\|");

        int nilaiA = dataA.length > 0 ? Integer.parseInt(dataA[0]) : 0;
        int nilaiB = dataB.length > 0 ? Integer.parseInt(dataB[0]) : 0;
        if (nilaiB != nilaiA) {
            return Integer.compare(nilaiB, nilaiA);
        }

        int waktuA = dataA.length > 1 ? Integer.parseInt(dataA[1]) : Integer.MAX_VALUE;
        int waktuB = dataB.length > 1 ? Integer.parseInt(dataB[1]) : Integer.MAX_VALUE;
        return Integer.compare(waktuA, waktuB);
    });

            ArrayList<String> daftarRanking = new ArrayList<>();
            int batasMax = Math.min(listMentah.size(), 10);
            for (int i = 0; i < batasMax; i++){
                String[] bagian = listMentah.get(i).split("\\|");
                String nilai = bagian.length > 0 ? bagian[0] : "0";
                String waktu = bagian.length > 1 ? bagian[1] : "0";
                String nama = bagian.length > 2 ? bagian[2] : "Anonim";
                String level = bagian.length > 3 ? bagian[3] : "Easy";

                daftarRanking.add("#" + (i + 1) + " " + nama + " (" + level + ") - Skor: " + nilai + " (" + waktu + " detik)");
            }

            if (daftarRanking.isEmpty()){
                daftarRanking.add("Belum ada data peringkat");
            }

            ArrayAdapter<String> adapter = new ArrayAdapter<>(
                    requireContext(),
                    android.R.layout.simple_list_item_1,
                    daftarRanking
            );
            listKosakata.setAdapter(adapter);
        }

        private String formatTextRekor(SharedPreferences prefs, String labelLevel, String suffixKey){
            int skor = prefs.getInt("SKOR_" + suffixKey, 0);
            if (skor == 0){
                return labelLevel + ": Belum ada rekor";
            }
            String nama = prefs.getString("NAMA_" + suffixKey, "Anonim");
            int waktu = prefs.getInt("WAKTU_" + suffixKey, 0);
            return labelLevel + ": " + skor + " - oleh " + nama + " (" + waktu + " detik)";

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

    }
}
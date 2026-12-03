package com.learntospell.myapplication;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Scanner;
import java.util.Set;

public class QuizFragment extends Fragment {

    private HashMap<String, String> kamusEasy, kamusMedium, kamusDifficult, kamus;
    private ArrayList<String> kataEasy, kataMedium, kataDifficult, kata;

    private int JUMLAH_OPSI = 5, JUMLAH_SOAL = 5, soalKe = 0;
    private RecyclerView rvOpsi;
    private OpsiAdapter adapter;
    private TextView textHasil, textSkor, textWaktu, textSoal;

    private String soal;
    private String levelTerpilih = "Easy";
    private String namaPemain = "Anonim";
    private ArrayList<String> opsiJawaban, listsalah;

    private int skorBenar = 0;
    private int skorSalah = 0;

    private static final String TAG_TIMER = "Timer";
    private static final long DURASI_SOAL = 15000;
    private CountDownTimer timer;
    private long sisaMs = DURASI_SOAL;

    // Pencatat total waktu pengerjaan kuis (milidetik)
    private long waktuTerpakaiMs = 0;
    private long waktuMulaiSoalMs = 0;

    private boolean sudahDijawab = false;
    private boolean hasilSudahDitampilkan = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_quiz, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        aturVisibilitasBottomNav(View.GONE);

        getParentFragmentManager().setFragmentResultListener(
                HasilKuisDialogFragment.REQUEST_KEY,
                getViewLifecycleOwner(),
                (requestKey, result) -> {
                    String aksi = result.getString(HasilKuisDialogFragment.KEY_AKSI);
                    if (HasilKuisDialogFragment.AKSI_MAIN_LAGI.equals(aksi)) {
                        mulaiUlangKuis();
                    } else if (HasilKuisDialogFragment.AKSI_MENU.equals(aksi)) {
                        NavHostFragment.findNavController(QuizFragment.this)
                                .popBackStack(R.id.menuFragment, false);
                    }
                }
        );

        getParentFragmentManager().setFragmentResultListener(
                KonfirmasiKeluarKuisDialogFragment.REQUEST_KEY,
                getViewLifecycleOwner(),
                (requestKey, result) -> {
                    boolean keluar = result.getBoolean(KonfirmasiKeluarKuisDialogFragment.KEY_KELUAR, false);
                    if (keluar) {
                        hentikanTimer();
                        NavHostFragment.findNavController(QuizFragment.this)
                                .popBackStack(R.id.menuFragment, false);
                    } else if (!sudahDijawab && sisaMs > 0 && timer == null) {
                        mulaiTimer(sisaMs);
                    }
                }
        );

        requireActivity().getOnBackPressedDispatcher().addCallback(
                getViewLifecycleOwner(),
                new OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        if (hasilSudahDitampilkan) {
                            NavHostFragment.findNavController(QuizFragment.this)
                                    .popBackStack(R.id.menuFragment, false);
                            return;
                        }
                        hentikanTimer();
                        new KonfirmasiKeluarKuisDialogFragment()
                                .show(getParentFragmentManager(), "KonfirmasiKeluarKuis");
                    }
                }
        );

        textHasil = view.findViewById(R.id.hasil);
        textSkor = view.findViewById(R.id.skor);
        textWaktu = view.findViewById(R.id.waktu);
        textSoal = view.findViewById(R.id.vocab);
        rvOpsi = view.findViewById(R.id.opsi);
        Button tombolBerikutnya = view.findViewById(R.id.tombolBerikutnya);

        rvOpsi.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new OpsiAdapter(position -> {
            periksaJawaban(position);
            Log.d("VocabQuiz", "Opsi diklik: posisi " + position);
        });
        rvOpsi.setAdapter(adapter);

        tombolBerikutnya.setOnClickListener(v -> letsPlay());

        kamus = new HashMap<>();
        kata = new ArrayList<>();
        listsalah = new ArrayList<>();

        kamusEasy = new HashMap<>();
        kataEasy = new ArrayList<>();
        kamusMedium = new HashMap<>();
        kataMedium = new ArrayList<>();
        kamusDifficult = new HashMap<>();
        kataDifficult = new ArrayList<>();

        readFromFile(R.raw.vocab_easy, kamusEasy, kataEasy);
        readFromFile(R.raw.vocab_medium, kamusMedium, kataMedium);
        readFromFile(R.raw.vocab_difficult, kamusDifficult, kataDifficult);

        if (getArguments() != null) {
            if (getArguments().getString("KEY_LEVEL") != null) {
                levelTerpilih = getArguments().getString("KEY_LEVEL");
            }
            if (getArguments().getString("KEY_NAMA") != null) {
                namaPemain = getArguments().getString("KEY_NAMA");
            }
        }

        pilihLevel(levelTerpilih);
        soalKe = 0;
        skorBenar = 0;
        skorSalah = 0;
        waktuTerpakaiMs = 0;
        waktuMulaiSoalMs = 0;
        sudahDijawab = false;
        hasilSudahDitampilkan = false;

        updateSkor();
        letsPlay();
    }

    private void pilihLevel(String level) {
        if ("Medium".equalsIgnoreCase(level)) {
            kamus = kamusMedium;
            kata = kataMedium;
        } else if ("Difficult".equalsIgnoreCase(level)) {
            kamus = kamusDifficult;
            kata = kataDifficult;
        } else {
            kamus = kamusEasy;
            kata = kataEasy;
        }
    }

    private void letsPlay() {
        if (soalKe >= JUMLAH_SOAL) {
            selesaiSesi();
            return;
        }

        soalKe++;
        sudahDijawab = false;
        opsiJawaban = new ArrayList<>();
        soal = null;
        textHasil.setText("");

        ArrayList<String> acak = new ArrayList<>(kata);
        Collections.shuffle(acak);
        soal = acak.get(0);

        for (int i = 0; i < JUMLAH_OPSI; i++) {
            opsiJawaban.add(kamus.get(acak.get(i)));
        }
        Collections.shuffle(opsiJawaban);

        textSoal.setText(soal);
        adapter.setOpsi(opsiJawaban, opsiJawaban.indexOf(kamus.get(soal)));

        sisaMs = DURASI_SOAL;
        mulaiTimer(sisaMs);
    }

    private void selesaiSesi() {
        if (hasilSudahDitampilkan) {
            return;
        }
        hasilSudahDitampilkan = true;
        hentikanTimer();
        sudahDijawab = true;

        int nilai = skorBenar * 100 / JUMLAH_SOAL;
        int totalDetik = (int) Math.max(1, Math.round(waktuTerpakaiMs / 1000.0));

        SharedPreferences prefs = requireContext()
                .getSharedPreferences("PREF_SKOR_TERBAIK", Context.MODE_PRIVATE);
        String levelKey = levelTerpilih.toUpperCase();
        String keySkor = "SKOR_" + levelKey;
        String keyNama = "NAMA_" + levelKey;
        String keyWaktu = "WAKTU_" + levelKey;

        int skorLama = prefs.getInt(keySkor, 0);
        int waktuLama = prefs.getInt(keyWaktu, Integer.MAX_VALUE);
        if (waktuLama <= 0) {
            waktuLama = Integer.MAX_VALUE;
        }

        SharedPreferences.Editor editor = prefs.edit();
        boolean rekorBaru = (nilai > 0) &&
                (nilai > skorLama || (nilai == skorLama && totalDetik < waktuLama));

        if (rekorBaru) {
            editor.putInt(keySkor, nilai);
            editor.putString(keyNama, namaPemain);
            editor.putInt(keyWaktu, totalDetik);
        }

        Set<String> riwayatKata = new HashSet<>(prefs.getStringSet("RIWAYAT_KATA", new HashSet<>()));
        for (String item : listsalah) {
            riwayatKata.add(item + "|" + levelTerpilih);
        }
        editor.putStringSet("RIWAYAT_KATA", riwayatKata);
        editor.apply();

        HasilKuisDialogFragment dialog = HasilKuisDialogFragment.newInstance(
                levelTerpilih,
                namaPemain,
                skorBenar,
                skorSalah,
                JUMLAH_SOAL,
                totalDetik
        );
        dialog.show(getParentFragmentManager(), "HasilKuisDialog");
    }

    private void mulaiUlangKuis() {
        hentikanTimer();
        soalKe = 0;
        skorBenar = 0;
        skorSalah = 0;
        waktuTerpakaiMs = 0;
        waktuMulaiSoalMs = 0;
        listsalah.clear();
        sisaMs = DURASI_SOAL;
        sudahDijawab = false;
        hasilSudahDitampilkan = false;

        textHasil.setText("");
        textWaktu.setText("15 detik");
        updateSkor();
        letsPlay();
    }

    private void periksaJawaban(int position) {
        sudahDijawab = true;
        hentikanTimer();
        adapter.tandaiJawaban(position);

        String benar = kamus.get(soal);
        String diklik = opsiJawaban.get(position);
        if (diklik.equals(benar)) {
            skorBenar++;
            textHasil.setText("Benar!");
        } else {
            skorSalah++;
            textHasil.setText("Salah. Jawaban benar: " + benar);
            listsalah.add(soal + ": " + benar);
        }
        updateSkor();
    }

    private void readFromFile(int resourceId, HashMap<String, String> kamus, ArrayList<String> kata) {
        Scanner scan = new Scanner(getResources().openRawResource(resourceId));
        while (scan.hasNextLine()) {
            String[] t = scan.nextLine().split("\\t");
            if (t.length >= 2) {
                kamus.put(t[0].trim(), t[1].trim());
                kata.add(t[0].trim());
            }
        }
        scan.close();
    }

    private void updateSkor() {
        textSkor.setText("soal no: " + soalKe + " Benar: " + skorBenar + "  Salah: " + skorSalah);
    }

    private void mulaiTimer(long durasi) {
        hentikanTimer();
        waktuMulaiSoalMs = System.currentTimeMillis();
        timer = new CountDownTimer(durasi, 1000) {
            @Override
            public void onTick(long ms) {
                sisaMs = ms;
                textWaktu.setText((ms + 999) / 1000 + " detik");
                Log.d(TAG_TIMER, "tick " + (ms + 999) / 1000);
            }

            @Override
            public void onFinish() {
                sisaMs = 0;
                textWaktu.setText("0 detik");
                waktuHabis();
            }
        }.start();
    }

    private void hentikanTimer() {
        if (waktuMulaiSoalMs > 0) {
            waktuTerpakaiMs += (System.currentTimeMillis() - waktuMulaiSoalMs);
            waktuMulaiSoalMs = 0;
        }
        if (timer != null) {
            timer.cancel();
            timer = null;
        }
    }

    private void waktuHabis() {
        sudahDijawab = true;
        if (waktuMulaiSoalMs > 0) {
            waktuTerpakaiMs += (System.currentTimeMillis() - waktuMulaiSoalMs);
            waktuMulaiSoalMs = 0;
        }
        skorSalah++;
        updateSkor();
        adapter.tandaiWaktuHabis();
        textHasil.setText("Waktu habis. Jawaban benar: " + kamus.get(soal));
    }

    private void aturVisibilitasBottomNav(int visibility) {
        if (getActivity() == null) return;
        View root = getActivity().findViewById(android.R.id.content);
        BottomNavigationView bottomNav = cariBottomNav(root);
        if (bottomNav != null) {
            bottomNav.setVisibility(visibility);
        }
    }

    private BottomNavigationView cariBottomNav(View view) {
        if (view instanceof BottomNavigationView) {
            return (BottomNavigationView) view;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                BottomNavigationView hasil = cariBottomNav(group.getChildAt(i));
                if (hasil != null) {
                    return hasil;
                }
            }
        }
        return null;
    }

    @Override
    public void onResume() {
        super.onResume();
        aturVisibilitasBottomNav(View.GONE);
        if (!sudahDijawab && sisaMs > 0 && timer == null) {
            mulaiTimer(sisaMs);
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        hentikanTimer();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        hentikanTimer();
        aturVisibilitasBottomNav(View.VISIBLE);
    }
}
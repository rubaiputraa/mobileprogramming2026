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
import androidx.lifecycle.ViewModelProvider;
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

    private QuizViewModel viewModel;

    private RecyclerView rvOpsi;
    private OpsiAdapter adapter;
    private TextView textHasil, textSkor, textWaktu, textSoal;

    private static final String TAG_TIMER = "Timer";
    private CountDownTimer timer;
    private long waktuMulaiSoalMs = 0;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_quiz, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(QuizViewModel.class);
        aturVisibilitasBottomNav(View.GONE);

        // Listener hasil dialog akhir kuis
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

        // Listener konfirmasi keluar saat permainan berlangsung
        getParentFragmentManager().setFragmentResultListener(
                KonfirmasiKeluarKuisDialogFragment.REQUEST_KEY,
                getViewLifecycleOwner(),
                (requestKey, result) -> {
                    boolean keluar = result.getBoolean(KonfirmasiKeluarKuisDialogFragment.KEY_KELUAR, false);
                    if (keluar) {
                        hentikanTimer();
                        NavHostFragment.findNavController(QuizFragment.this)
                                .popBackStack(R.id.menuFragment, false);
                    } else if (!viewModel.sudahDijawab && viewModel.sisaMs > 0 && timer == null) {
                        mulaiTimer(viewModel.sisaMs);
                    }
                }
        );

        // Penanganan tombol Back agar memunculkan dialog konfirmasi keluar kuis
        requireActivity().getOnBackPressedDispatcher().addCallback(
                getViewLifecycleOwner(),
                new OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        if (viewModel.hasilSudahDitampilkan) {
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
            if (!viewModel.sudahDijawab) {
                periksaJawaban(position);
                Log.d("VocabQuiz", "Opsi diklik: posisi " + position);
            }
        });
        rvOpsi.setAdapter(adapter);

        tombolBerikutnya.setOnClickListener(v -> letsPlay());

        // Inisialisasi sesi hanya dijalankan sekali agar tidak ter-reset saat layar diputar
        if (!viewModel.isInitialized) {
            if (getArguments() != null) {
                if (getArguments().getString("KEY_LEVEL") != null) {
                    viewModel.levelTerpilih = getArguments().getString("KEY_LEVEL");
                }
                if (getArguments().getString("KEY_NAMA") != null) {
                    viewModel.namaPemain = getArguments().getString("KEY_NAMA");
                }
            }
            muatKamusSesuaiLevel(viewModel.levelTerpilih);
            viewModel.resetUntukSesiBaru();
            viewModel.isInitialized = true;

            updateSkor();
            letsPlay();
        } else {
            pulihkanTampilanDariViewModel();
        }
    }

    private void muatKamusSesuaiLevel(String level) {
        viewModel.kamus.clear();
        viewModel.kata.clear();

        int resId = R.raw.vocab_easy;
        if ("Medium".equalsIgnoreCase(level)) {
            resId = R.raw.vocab_medium;
        } else if ("Difficult".equalsIgnoreCase(level)) {
            resId = R.raw.vocab_difficult;
        }
        readFromFile(resId, viewModel.kamus, viewModel.kata);
    }

    private void pulihkanTampilanDariViewModel() {
        textSoal.setText(viewModel.soalSekarang);
        textHasil.setText(viewModel.teksHasil);
        updateSkor();

        int indeksBenar = viewModel.opsiSekarang.indexOf(viewModel.kamus.get(viewModel.soalSekarang));
        adapter.setOpsi(viewModel.opsiSekarang, indeksBenar);

        if (viewModel.sudahDijawab) {
            if (viewModel.posisiDipilih >= 0) {
                adapter.tandaiJawaban(viewModel.posisiDipilih);
            } else if (viewModel.posisiDipilih == -2) {
                adapter.tandaiWaktuHabis();
            }
        }

        long detikTersisa = (viewModel.sisaMs + 999) / 1000;
        textWaktu.setText(detikTersisa + " detik");

        if (!viewModel.sudahDijawab && viewModel.sisaMs > 0) {
            mulaiTimer(viewModel.sisaMs);
        }
    }

    private void letsPlay() {
        hentikanTimer();

        if (viewModel.soalKe >= viewModel.jumlahSoal) {
            selesaiSesi();
            return;
        }

        viewModel.soalKe++;
        viewModel.sudahDijawab = false;
        viewModel.posisiDipilih = -1;
        viewModel.teksHasil = "";
        viewModel.opsiSekarang.clear();

        textHasil.setText("");

        ArrayList<String> acak = new ArrayList<>(viewModel.kata);
        Collections.shuffle(acak);
        viewModel.soalSekarang = acak.get(0);

        for (int i = 0; i < viewModel.jumlahOpsi; i++) {
            viewModel.opsiSekarang.add(viewModel.kamus.get(acak.get(i)));
        }
        Collections.shuffle(viewModel.opsiSekarang);

        textSoal.setText(viewModel.soalSekarang);
        updateSkor();

        int indeksBenar = viewModel.opsiSekarang.indexOf(viewModel.kamus.get(viewModel.soalSekarang));
        adapter.setOpsi(viewModel.opsiSekarang, indeksBenar);

        viewModel.sisaMs = QuizViewModel.DURASI_SOAL;
        mulaiTimer(viewModel.sisaMs);
    }

    private void periksaJawaban(int position) {
        viewModel.sudahDijawab = true;
        viewModel.posisiDipilih = position;
        hentikanTimer();
        adapter.tandaiJawaban(position);

        String benar = viewModel.kamus.get(viewModel.soalSekarang);
        String diklik = viewModel.opsiSekarang.get(position);
        if (diklik.equals(benar)) {
            viewModel.skorBenar++;
            viewModel.teksHasil = "Benar!";
        } else {
            viewModel.skorSalah++;
            viewModel.teksHasil = "Salah. Jawaban benar: " + benar;
            viewModel.listSalah.add(viewModel.soalSekarang + ": " + benar);
        }
        textHasil.setText(viewModel.teksHasil);
        updateSkor();
    }

    private void waktuHabis() {
        viewModel.sudahDijawab = true;
        viewModel.posisiDipilih = -2;
        if (waktuMulaiSoalMs > 0) {
            viewModel.waktuTerpakaiMs += (System.currentTimeMillis() - waktuMulaiSoalMs);
            waktuMulaiSoalMs = 0;
        }
        viewModel.skorSalah++;
        viewModel.teksHasil = "Waktu habis. Jawaban benar: " + viewModel.kamus.get(viewModel.soalSekarang);
        viewModel.listSalah.add(viewModel.soalSekarang + ": " + viewModel.kamus.get(viewModel.soalSekarang));

        textHasil.setText(viewModel.teksHasil);
        updateSkor();
        adapter.tandaiWaktuHabis();
    }

    private void selesaiSesi() {
        if (viewModel.hasilSudahDitampilkan) {
            return;
        }
        viewModel.hasilSudahDitampilkan = true;
        hentikanTimer();
        viewModel.sudahDijawab = true;

        int nilai = viewModel.skorBenar * 100 / viewModel.jumlahSoal;
        int totalDetik = (int) Math.max(1, Math.round(viewModel.waktuTerpakaiMs / 1000.0));

        SharedPreferences prefs = requireContext()
                .getSharedPreferences("PREF_SKOR_TERBAIK", Context.MODE_PRIVATE);
        String levelKey = viewModel.levelTerpilih.toUpperCase();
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
            editor.putString(keyNama, viewModel.namaPemain);
            editor.putInt(keyWaktu, totalDetik);
        }

        Set<String> riwayatKata = new HashSet<>(prefs.getStringSet("RIWAYAT_KATA", new HashSet<>()));
        for (String item : viewModel.listSalah) {
            riwayatKata.add(item + "|" + viewModel.levelTerpilih);
        }
        editor.putStringSet("RIWAYAT_KATA", riwayatKata);
        editor.apply();

        HasilKuisDialogFragment dialog = HasilKuisDialogFragment.newInstance(
                viewModel.levelTerpilih,
                viewModel.namaPemain,
                viewModel.skorBenar,
                viewModel.skorSalah,
                viewModel.jumlahSoal,
                totalDetik
        );
        dialog.show(getParentFragmentManager(), "HasilKuisDialog");
    }

    private void mulaiUlangKuis() {
        hentikanTimer();
        viewModel.resetUntukSesiBaru();
        textHasil.setText("");
        textWaktu.setText("15 detik");
        updateSkor();
        letsPlay();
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
        textSkor.setText("Soal " + viewModel.soalKe + "/" + viewModel.jumlahSoal
                + " | Benar: " + viewModel.skorBenar + " | Salah: " + viewModel.skorSalah);
    }

    private void mulaiTimer(long durasi) {
        hentikanTimer();
        waktuMulaiSoalMs = System.currentTimeMillis();
        timer = new CountDownTimer(durasi, 1000) {
            @Override
            public void onTick(long ms) {
                viewModel.sisaMs = ms;
                textWaktu.setText((ms + 999) / 1000 + " detik");
                Log.d(TAG_TIMER, "tick " + (ms + 999) / 1000);
            }

            @Override
            public void onFinish() {
                viewModel.sisaMs = 0;
                textWaktu.setText("0 detik");
                waktuHabis();
            }
        }.start();
    }

    private void hentikanTimer() {
        if (waktuMulaiSoalMs > 0) {
            viewModel.waktuTerpakaiMs += (System.currentTimeMillis() - waktuMulaiSoalMs);
            waktuMulaiSoalMs = 0;
        }
        if (timer != null) {
            timer.cancel();
            timer = null;
        }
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
        if (!viewModel.sudahDijawab && viewModel.sisaMs > 0 && timer == null) {
            mulaiTimer(viewModel.sisaMs);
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
        // Memastikan timer.cancel() dipanggil bersih saat view dihancurkan
        hentikanTimer();
        aturVisibilitasBottomNav(View.VISIBLE);
    }
}
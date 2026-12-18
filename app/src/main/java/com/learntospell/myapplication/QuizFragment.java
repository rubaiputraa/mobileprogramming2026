package com.learntospell.myapplication;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Scanner;
import java.util.Set;

public class QuizFragment extends Fragment {

    private QuizViewModel viewModel;

    private LinearLayout containerOpsi;
    private TextView textHasil, textSkor, textWaktu, textSoal;

    private static final String TAG_TIMER = "Timer";
    private CountDownTimer timer;
    private long waktuMulaiSoalMs = 0;
    private MaterialButton btnHint;
    private TextView tvHint;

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
        containerOpsi = view.findViewById(R.id.containerOpsi);
        btnHint = view.findViewById(R.id.btnHint);
        tvHint = view.findViewById(R.id.tvHint);


        Button tombolBerikutnya = view.findViewById(R.id.tombolBerikutnya);
        btnHint.setOnClickListener(v -> tampilkanHint());

        tombolBerikutnya.setOnClickListener(v -> letsPlay());

        // Inisialisasi sesi hanya dijalankan sekali agar aman saat rotasi layar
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

    // Menentukan kamus dan jumlah opsi jawaban dinamis sesuai level
    private void muatKamusSesuaiLevel(String level) {
        viewModel.kamus.clear();
        viewModel.kata.clear();

        int resId;
        if ("Medium".equalsIgnoreCase(level)) {
            resId = R.raw.vocab_medium;
            viewModel.jumlahOpsi = 4;
        } else if ("Difficult".equalsIgnoreCase(level)) {
            resId = R.raw.vocab_difficult;
            viewModel.jumlahOpsi = 5;
        } else {
            resId = R.raw.vocab_easy;
            viewModel.jumlahOpsi = 3;
        }
        readFromFile(resId, viewModel.kamus, viewModel.kata);
    }

    // Membuat tombol opsi jawaban secara programatik menggunakan addView()
    private void bangunOpsiDinamis() {
        containerOpsi.removeAllViews();
        float density = getResources().getDisplayMetrics().density;
        int marginBawahPx = (int) (10 * density);
        int radiusPx = (int) (12 * density);

        for (int i = 0; i < viewModel.opsiSekarang.size(); i++) {
            final int posisi = i;
            String teksOpsi = viewModel.opsiSekarang.get(i);

            MaterialButton btnOpsi = new MaterialButton(
                    requireContext(),
                    null,
                    com.google.android.material.R.attr.materialButtonOutlinedStyle
            );

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            params.setMargins(0, 0, 0, marginBawahPx);
            btnOpsi.setLayoutParams(params);
            btnOpsi.setCornerRadius(radiusPx);
            btnOpsi.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            btnOpsi.setPadding(36, 28, 36, 28);
            btnOpsi.setAllCaps(false);
            btnOpsi.setText((char) ('A' + i) + ".  " + teksOpsi);

            btnOpsi.setOnClickListener(v -> {
                if (!viewModel.sudahDijawab) {
                    periksaJawaban(posisi);
                    Log.d("VocabQuiz", "Opsi programatik diklik: posisi " + posisi);
                }
            });

            containerOpsi.addView(btnOpsi);
        }

        if (viewModel.sudahDijawab) {
            tandaiStatusTombolOpsi();
        }
    }
    private void tandaiStatusTombolOpsi() {
        String jawabanBenar = viewModel.kamus.get(viewModel.soalSekarang);

        for (int i = 0; i < containerOpsi.getChildCount(); i++) {
            View child = containerOpsi.getChildAt(i);
            if (!(child instanceof MaterialButton)) continue;

            MaterialButton btn = (MaterialButton) child;
            btn.setEnabled(false);

            String teksItem = viewModel.opsiSekarang.get(i);
            if (teksItem.equals(jawabanBenar)) {
                btn.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#2E7D32")));
                btn.setTextColor(Color.WHITE);
            } else if (i == viewModel.posisiDipilih) {
                btn.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#C62828")));
                btn.setTextColor(Color.WHITE);
            }
        }
    }

    private void pulihkanTampilanDariViewModel() {
        textSoal.setText(viewModel.soalSekarang);
        textHasil.setText(viewModel.teksHasil);
        updateSkor();
        bangunOpsiDinamis();
        perbaruiTampilanHint();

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
        viewModel.hintSudahDigunakan = false;
        viewModel.teksHasil = "";
        viewModel.opsiSekarang.clear();

        textHasil.setText("");

        ArrayList<String> acak = new ArrayList<>(viewModel.kata);
        Collections.shuffle(acak);
        viewModel.soalSekarang = acak.get(0);

        int batasOpsi = Math.min(viewModel.jumlahOpsi, acak.size());
        for (int i = 0; i < batasOpsi; i++) {
            viewModel.opsiSekarang.add(viewModel.kamus.get(acak.get(i)));
        }
        Collections.shuffle(viewModel.opsiSekarang);

        textSoal.setText(viewModel.soalSekarang);
        updateSkor();
        bangunOpsiDinamis();perbaruiTampilanHint();

        viewModel.sisaMs = QuizViewModel.DURASI_SOAL;
        mulaiTimer(viewModel.sisaMs);
    }

    private void periksaJawaban(int position) {
        viewModel.sudahDijawab = true;
        viewModel.posisiDipilih = position;
        hentikanTimer();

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
        tandaiStatusTombolOpsi();
        perbaruiTampilanHint();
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
        tandaiStatusTombolOpsi();
        perbaruiTampilanHint();
    }

    private void selesaiSesi() {
        if (viewModel.hasilSudahDitampilkan) {
            return;
        }
        viewModel.hasilSudahDitampilkan = true;
        hentikanTimer();
        viewModel.sudahDijawab = true;

        long totalDetik = Math.max(1L, Math.round(viewModel.waktuTerpakaiMs / 1000.0));

        SharedPreferences prefs = requireContext()
                .getSharedPreferences("PREF_SKOR_TERBAIK", Context.MODE_PRIVATE);
        String levelKey = viewModel.levelTerpilih.toUpperCase();
        SharedPreferences.Editor editor = prefs.edit();

        // Simpan ke peringkat Top 3 per level jika minimal 1 soal terjawab benar
        if (viewModel.skorBenar > 0) {
            ArrayList<RekorEntry> daftarRekor = new ArrayList<>();

            for (int rank = 1; rank <= 3; rank++) {
                String namaLama = prefs.getString("NAMA_" + levelKey + "_" + rank, "");
                int skorLama = prefs.getInt("SKOR_" + levelKey + "_" + rank, 0);
                long waktuLama = prefs.getLong("WAKTU_" + levelKey + "_" + rank, Long.MAX_VALUE);
                if (!namaLama.isEmpty() && skorLama > 0) {
                    daftarRekor.add(new RekorEntry(namaLama, skorLama, waktuLama));
                }
            }

            daftarRekor.add(new RekorEntry(viewModel.namaPemain, viewModel.skorBenar, totalDetik));

            Collections.sort(daftarRekor, (a, b) -> {
                if (b.skor != a.skor) {
                    return Integer.compare(b.skor, a.skor);
                }
                return Long.compare(a.waktu, b.waktu);
            });

            int batas = Math.min(3, daftarRekor.size());
            for (int i = 0; i < batas; i++) {
                int rank = i + 1;
                RekorEntry entry = daftarRekor.get(i);
                editor.putString("NAMA_" + levelKey + "_" + rank, entry.nama);
                editor.putInt("SKOR_" + levelKey + "_" + rank, entry.skor);
                editor.putLong("WAKTU_" + levelKey + "_" + rank, entry.waktu);
            }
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
                (int) totalDetik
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

    private void tampilkanHint(){
        if (viewModel.sudahDijawab || viewModel.hintSudahDigunakan){
            return;
        }
        String benar = viewModel.kamus.get(viewModel.soalSekarang);

        if (benar != null && !benar.isEmpty()){
            viewModel.hintSudahDigunakan = true;
            perbaruiTampilanHint();
        }
    }

    private void perbaruiTampilanHint(){
        if (viewModel.hintSudahDigunakan){
            String benar = viewModel.kamus.get(viewModel.soalSekarang);

            if (benar != null && !benar.isEmpty()){
                tvHint.setText("Clue: awalan '" + benar.charAt(0) + "' (" + benar.length() + " huruf)");
                tvHint.setVisibility(View.VISIBLE);
            }
            btnHint.setEnabled(false);
        }
        else{
            tvHint.setText("");
            tvHint.setVisibility(View.GONE);

            btnHint.setEnabled(!viewModel.sudahDijawab);
        }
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
        hentikanTimer();
        aturVisibilitasBottomNav(View.VISIBLE);
    }

    private static class RekorEntry {
        final String nama;
        final int skor;
        final long waktu;

        RekorEntry(String nama, int skor, long waktu) {
            this.nama = nama;
            this.skor = skor;
            this.waktu = waktu;
        }
    }
}
package com.learntospell.myapplication;

import androidx.lifecycle.ViewModel;

import java.util.ArrayList;
import java.util.HashMap;

public class QuizViewModel extends ViewModel {

    public boolean isInitialized = false;

    public HashMap<String, String> kamus = new HashMap<>();
    public ArrayList<String> kata = new ArrayList<>();

    public String levelTerpilih = "Easy";
    public String namaPemain = "Anonim";
    public int jumlahOpsi = 3;
    public final int jumlahSoal = 5;

    public int soalKe = 0;
    public int skorBenar = 0;
    public int skorSalah = 0;

    public String soalSekarang = "";
    public ArrayList<String> opsiSekarang = new ArrayList<>();
    public ArrayList<String> listSalah = new ArrayList<>();

    public boolean sudahDijawab = false;
    public  boolean hintSudahDigunakan = false;
    public int posisiDipilih = -1; // -1: belum dijawab, -2: waktu habis, >=0: indeks opsi dipilih
    public String teksHasil = "";

    public static final long DURASI_SOAL = 15000;
    public long sisaMs = DURASI_SOAL;
    public long waktuTerpakaiMs = 0;

    public boolean hasilSudahDitampilkan = false;

    public void resetUntukSesiBaru() {
        soalKe = 0;
        skorBenar = 0;
        skorSalah = 0;
        soalSekarang = "";
        opsiSekarang.clear();
        listSalah.clear();
        sudahDijawab = false;
        posisiDipilih = -1;
        hintSudahDigunakan = false;
        teksHasil = "";
        sisaMs = DURASI_SOAL;
        waktuTerpakaiMs = 0;
        hasilSudahDitampilkan = false;
    }
}
package com.veteriner.model;

import java.time.LocalDate;
import java.util.List;

public class UyariResponse {
    private List<Urun> kritikStok;
    private List<SktUyarisi> skt;

    public List<Urun> getKritikStok() { return kritikStok; }
    public List<SktUyarisi> getSkt() { return skt; }

    public static class SktUyarisi {
        private String urunAd;
        private int kalanMiktar;
        private LocalDate sonKullanmaTarihi;
        private int kalanGun; // tarihi geçmişse eksi

        public String getUrunAd() { return urunAd; }
        public int getKalanMiktar() { return kalanMiktar; }
        public LocalDate getSonKullanmaTarihi() { return sonKullanmaTarihi; }
        public int getKalanGun() { return kalanGun; }
    }
}

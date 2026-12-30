package com.veteriner.model;

import java.time.LocalDate;

public class Urun {
    private Integer id;
    private String ad;
    private String aciklama;
    private String marka;
    private String birim;
    private Double alisFiyati;
    private Double satisFiyati;
    private Integer stokMiktari;
    private Integer kritikStok;
    private Integer kategoriId;
    private Integer satilabilirStok; // tarihi geçmemiş partilerin toplamı
    private LocalDate enYakinSkt;
    private LocalDate sonKullanmaTarihi; // yalnızca yeni üründe açılış stoğu için

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getAd() { return ad; }
    public void setAd(String ad) { this.ad = ad; }

    public String getAciklama() { return aciklama; }
    public void setAciklama(String aciklama) { this.aciklama = aciklama; }

    public String getMarka() { return marka; }
    public void setMarka(String marka) { this.marka = marka; }

    public String getBirim() { return birim; }
    public void setBirim(String birim) { this.birim = birim; }

    public Double getAlisFiyati() { return alisFiyati; }
    public void setAlisFiyati(Double alisFiyati) { this.alisFiyati = alisFiyati; }

    public Double getSatisFiyati() { return satisFiyati; }
    public void setSatisFiyati(Double satisFiyati) { this.satisFiyati = satisFiyati; }

    public Integer getStokMiktari() { return stokMiktari; }
    public void setStokMiktari(Integer stokMiktari) { this.stokMiktari = stokMiktari; }

    public Integer getKritikStok() { return kritikStok; }
    public void setKritikStok(Integer kritikStok) { this.kritikStok = kritikStok; }

    public Integer getKategoriId() { return kategoriId; }
    public void setKategoriId(Integer kategoriId) { this.kategoriId = kategoriId; }

    public Integer getSatilabilirStok() { return satilabilirStok; }
    public LocalDate getEnYakinSkt() { return enYakinSkt; }

    public void setSonKullanmaTarihi(LocalDate sonKullanmaTarihi) { this.sonKullanmaTarihi = sonKullanmaTarihi; }
}

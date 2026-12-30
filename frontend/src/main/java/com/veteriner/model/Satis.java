package com.veteriner.model;

import com.google.gson.annotations.SerializedName;
import java.time.LocalDateTime;
import java.util.List;

public class Satis {
    private Integer id;
    private Integer musteriId;
    private String musteriAdi;
    private Double toplamTutar;
    private Double odenenTutar;
    private Double kalanTutar;
    private SatisIptali iptal; // iptal edilmediyse null
    private LocalDateTime tarih;
    @SerializedName("detaylar")
    private List<SatisDetay> satisDetaylari;

    public String getMusteriAdi() {
        return musteriAdi;
    }

    public Double getOdenenTutar() {
        return odenenTutar;
    }

    public Double getKalanTutar() {
        return kalanTutar;
    }

    public SatisIptali getIptal() {
        return iptal;
    }

    // Getter ve Setter ekliyom
    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getMusteriId() {
        return musteriId;
    }

    public void setMusteriId(Integer musteriId) {
        this.musteriId = musteriId;
    }

    public Double getToplamTutar() {
        return toplamTutar;
    }

    public void setToplamTutar(Double toplamTutar) {
        this.toplamTutar = toplamTutar;
    }

    public LocalDateTime getTarih() {
        return tarih;
    }

    public void setTarih(LocalDateTime tarih) {
        this.tarih = tarih;
    }

    public List<SatisDetay> getSatisDetaylari() {
        return satisDetaylari;
    }

    public void setSatisDetaylari(List<SatisDetay> satisDetaylari) {
        this.satisDetaylari = satisDetaylari;
    }
}

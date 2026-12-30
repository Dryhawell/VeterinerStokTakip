package com.veteriner.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class StokHareketi {
    private Integer id;
    private LocalDateTime tarih;
    private Integer urunId;
    private String urunAd;
    private String tur;
    private Integer miktar;
    private LocalDate sonKullanmaTarihi;
    private String aciklama;

    public Integer getId() { return id; }
    public LocalDateTime getTarih() { return tarih; }
    public Integer getUrunId() { return urunId; }
    public String getUrunAd() { return urunAd; }
    public String getTur() { return tur; }
    public Integer getMiktar() { return miktar; }
    public LocalDate getSonKullanmaTarihi() { return sonKullanmaTarihi; }
    public String getAciklama() { return aciklama; }
}

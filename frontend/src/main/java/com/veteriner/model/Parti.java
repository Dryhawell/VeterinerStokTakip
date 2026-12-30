package com.veteriner.model;

import java.time.LocalDate;

/** Aynı anda alınmış, aynı son kullanma tarihli ürün grubu. */
public class Parti {
    private Integer id;
    private Integer urunId;
    private LocalDate sonKullanmaTarihi;
    private Integer kalanMiktar;

    public Integer getId() { return id; }
    public Integer getUrunId() { return urunId; }
    public LocalDate getSonKullanmaTarihi() { return sonKullanmaTarihi; }
    public Integer getKalanMiktar() { return kalanMiktar; }
}

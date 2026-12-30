package com.veteriner.model;

import com.google.gson.annotations.SerializedName;

public class KategoriOzet {
    private String ad;
    @SerializedName("urunSayisi")
    private int urunSayisi;
    @SerializedName("stokDegeri")
    private double stokDegeri;
    
    public KategoriOzet() {
    }
    
    public KategoriOzet(String ad, int urunSayisi) {
        this.ad = ad;
        this.urunSayisi = urunSayisi;
    }
    
    public String getAd() {
        return ad;
    }
    
    public void setAd(String ad) {
        this.ad = ad;
    }
    
    public int getUrunSayisi() {
        return urunSayisi;
    }
    
    public void setUrunSayisi(int urunSayisi) {
        this.urunSayisi = urunSayisi;
    }

    public double getStokDegeri() {
        return stokDegeri;
    }

    public void setStokDegeri(double stokDegeri) {
        this.stokDegeri = stokDegeri;
    }
}

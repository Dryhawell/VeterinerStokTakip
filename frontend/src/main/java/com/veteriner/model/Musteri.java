package com.veteriner.model;

public class Musteri {
    private Integer id;
    private String ad;
    private String telefon;
    private String adres;
    private Double bakiye;
    private String soyad;
    private String email;
    private Double borc;
    private boolean borcDuzenlenebilir;

    // Getters and Setters
    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getAd() {
        return ad;
    }

    public void setAd(String ad) {
        this.ad = ad;
    }

    public String getTelefon() {
        return telefon;
    }

    public void setTelefon(String telefon) {
        this.telefon = telefon;
    }

    public String getAdres() {
        return adres;
    }

    public void setAdres(String adres) {
        this.adres = adres;
    }

    public Double getBakiye() {
        return bakiye;
    }

    public void setBakiye(Double bakiye) {
        this.bakiye = bakiye;
    }

    public String getSoyad() {
        return soyad;
    }

    public void setSoyad(String soyad) {
        this.soyad = soyad;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public boolean isBorcDuzenlenebilir() {
        return borcDuzenlenebilir;
    }

    public Double getBorc() {
        return borc;
    }

    public void setBorc(Double borc) {
        this.borc = borc;
    }
}

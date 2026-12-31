package com.veteriner.service;

import com.veteriner.model.*;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.*;
import java.util.List;

public interface ApiInterface {
    // Dashboard
    @GET("dashboard/")
    Call<Dashboard> getDashboard();

    // Kategori endpoints
    @GET("kategoriler/?limit=100000")
    Call<List<Kategori>> getKategoriler();

    @POST("kategoriler/")
    Call<Kategori> createKategori(@Body Kategori kategori);

    @PUT("kategoriler/{id}")
    Call<Kategori> updateKategori(@Path("id") int id, @Body Kategori kategori);

    @DELETE("kategoriler/{id}")
    Call<Void> deleteKategori(@Path("id") int id);

    // Ürün endpoints
    @GET("urunler/?limit=100000")
    Call<List<Urun>> getUrunler();

    @POST("urunler/")
    Call<Urun> createUrun(@Body Urun urun);

    @PUT("urunler/{id}")
    Call<Urun> updateUrun(@Path("id") int id, @Body Urun urun);

    @DELETE("urunler/{id}")
    Call<Void> deleteUrun(@Path("id") int id);

    // Stok endpoints
    @GET("urunler/{id}/partiler")
    Call<List<Parti>> getPartiler(@Path("id") int urunId);

    @POST("stok-girisi/")
    Call<Parti> createStokGirisi(@Body StokGirisi giris);

    @POST("stok-cikisi/")
    Call<Parti> createStokCikisi(@Body StokCikisi cikis);

    @GET("stok-hareketleri/?limit=100000")
    Call<List<StokHareketi>> getStokHareketleri();

    @GET("uyarilar/")
    Call<UyariResponse> getUyarilar();

    @GET("yedek-durumu/")
    Call<YedekDurumu> getYedekDurumu();

    // Raporlar
    @GET("raporlar/{tur}")
    Call<ResponseBody> getRapor(@Path("tur") String tur, @Query("bicim") String bicim,
                                @Query("baslangic") String baslangic, @Query("bitis") String bitis);

    // Müşteri endpoints
    @GET("musteriler/?limit=100000")
    Call<List<Musteri>> getMusteriler();

    @POST("musteriler/")
    Call<Musteri> createMusteri(@Body Musteri musteri);

    @PUT("musteriler/{id}")
    Call<Musteri> updateMusteri(@Path("id") int id, @Body Musteri musteri);

    @DELETE("musteriler/{id}")
    Call<Void> deleteMusteri(@Path("id") int id);

    // Satış endpoints
    @GET("satislar/?limit=100000")
    Call<List<Satis>> getSatislar(@Query("baslangic_tarihi") String baslangic, @Query("bitis_tarihi") String bitis);

    @POST("satislar/{id}/iptal")
    Call<Satis> iptalSatis(@Path("id") int id, @Body SatisIptalCreate iptal);

    @POST("satislar/")
    Call<Satis> createSatis(@Body SatisCreate satis);

    @GET("satislar/{id}")
    Call<Satis> getSatisById(@Path("id") Integer id);

    // Ödemeler
    @GET("odemeler/?limit=100000")
    Call<List<Odeme>> getOdemeler(@Query("musteri_id") Integer musteriId);

    @POST("odemeler/")
    Call<Odeme> createOdeme(@Body Odeme odeme);
}

package com.veteriner.service;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.veteriner.model.*;
import javafx.application.Platform;
import retrofit2.Call;
import retrofit2.Response;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/**
 * Backend çağrıları. İstekler arka planda çalışır, sonuçlar JavaFX thread'inde
 * teslim edilir; bu yüzden thenAccept/exceptionally içinde arayüz güncellenebilir.
 */
public class ApiService {
    private static ApiService instance;
    private final ApiInterface api = RetrofitClient.createService(ApiInterface.class);

    private ApiService() {
    }

    public static synchronized ApiService getInstance() {
        if (instance == null) {
            instance = new ApiService();
        }
        return instance;
    }

    public CompletableFuture<Dashboard> getDashboard() {
        return istek(api.getDashboard(), "Dashboard verisi alınamadı");
    }

    public CompletableFuture<List<Kategori>> getKategoriler() {
        return istek(api.getKategoriler(), "Kategoriler alınamadı");
    }

    public CompletableFuture<Kategori> createKategori(Kategori kategori) {
        return istek(api.createKategori(kategori), "Kategori eklenemedi");
    }

    public CompletableFuture<Kategori> updateKategori(Integer id, Kategori kategori) {
        return istek(api.updateKategori(id, kategori), "Kategori güncellenemedi");
    }

    public CompletableFuture<Void> deleteKategori(Integer id) {
        return istek(api.deleteKategori(id), "Kategori silinemedi");
    }

    public CompletableFuture<List<Urun>> getUrunler() {
        return istek(api.getUrunler(), "Ürünler alınamadı");
    }

    public CompletableFuture<Urun> createUrun(Urun urun) {
        return istek(api.createUrun(urun), "Ürün eklenemedi");
    }

    public CompletableFuture<Urun> updateUrun(Integer id, Urun urun) {
        return istek(api.updateUrun(id, urun), "Ürün güncellenemedi");
    }

    public CompletableFuture<Void> deleteUrun(Integer id) {
        return istek(api.deleteUrun(id), "Ürün silinemedi");
    }

    public CompletableFuture<List<Parti>> getPartiler(Integer urunId) {
        return istek(api.getPartiler(urunId), "Partiler alınamadı");
    }

    public CompletableFuture<Parti> createStokGirisi(StokGirisi giris) {
        return istek(api.createStokGirisi(giris), "Stok girişi yapılamadı");
    }

    public CompletableFuture<Parti> createStokCikisi(StokCikisi cikis) {
        return istek(api.createStokCikisi(cikis), "Stoktan düşülemedi");
    }

    public CompletableFuture<List<StokHareketi>> getStokHareketleri() {
        return istek(api.getStokHareketleri(), "Stok hareketleri alınamadı");
    }

    public CompletableFuture<UyariResponse> getUyarilar() {
        return istek(api.getUyarilar(), "Uyarılar alınamadı");
    }

    public CompletableFuture<YedekDurumu> getYedekDurumu() {
        return istek(api.getYedekDurumu(), "Yedek durumu alınamadı");
    }

    /** Tarihler null ise backend içinde bulunulan ayı kullanır. */
    public CompletableFuture<byte[]> getRapor(String tur, String bicim, LocalDate baslangic, LocalDate bitis) {
        return istek(api.getRapor(tur, bicim,
                baslangic != null ? baslangic.toString() : null,
                bitis != null ? bitis.toString() : null), "Rapor oluşturulamadı")
            .thenApply(govde -> {
                try {
                    return govde.bytes();
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            });
    }

    public CompletableFuture<List<Musteri>> getMusteriler() {
        return istek(api.getMusteriler(), "Müşteriler alınamadı");
    }

    public CompletableFuture<Musteri> createMusteri(Musteri musteri) {
        return istek(api.createMusteri(musteri), "Müşteri eklenemedi");
    }

    public CompletableFuture<Musteri> updateMusteri(Integer id, Musteri musteri) {
        return istek(api.updateMusteri(id, musteri), "Müşteri güncellenemedi");
    }

    public CompletableFuture<Void> deleteMusteri(Integer id) {
        return istek(api.deleteMusteri(id), "Müşteri silinemedi");
    }

    /** İki tarih de dahildir. */
    public CompletableFuture<List<Satis>> getSatislar(LocalDate baslangic, LocalDate bitis) {
        return istek(api.getSatislar(baslangic + "T00:00:00", bitis + "T23:59:59.999999"), "Satışlar alınamadı");
    }

    public CompletableFuture<Satis> iptalSatis(Integer id, String neden) {
        return istek(api.iptalSatis(id, new SatisIptalCreate(neden)), "Satış iptal edilemedi");
    }

    public CompletableFuture<Satis> createSatis(SatisCreate satisCreate) {
        return istek(api.createSatis(satisCreate), "Satış kaydedilemedi");
    }

    public CompletableFuture<Satis> getSatisById(Integer id) {
        return istek(api.getSatisById(id), "Satış bulunamadı");
    }

    public CompletableFuture<List<Odeme>> getOdemeler(Integer musteriId) {
        return istek(api.getOdemeler(musteriId), "Ödemeler alınamadı");
    }

    public CompletableFuture<Odeme> createOdeme(Odeme odeme) {
        return istek(api.createOdeme(odeme), "Ödeme kaydedilemedi");
    }

    /** CompletableFuture'ın sardığı hatadan kullanıcıya gösterilecek mesajı çıkarır. */
    public static String hataMesaji(Throwable hata) {
        while (hata instanceof CompletionException && hata.getCause() != null) {
            hata = hata.getCause();
        }
        return hata.getMessage() != null ? hata.getMessage() : hata.toString();
    }

    private <T> CompletableFuture<T> istek(Call<T> call, String hataBasligi) {
        CompletableFuture<T> sonuc = new CompletableFuture<>();
        CompletableFuture.runAsync(() -> {
            try {
                T yanit = calistir(call, hataBasligi);
                Platform.runLater(() -> sonuc.complete(yanit));
            } catch (ApiException e) {
                Platform.runLater(() -> sonuc.completeExceptionally(e));
            }
        });
        return sonuc;
    }

    private <T> T calistir(Call<T> call, String hataBasligi) {
        try {
            Response<T> response = call.execute();
            if (response.isSuccessful()) {
                return response.body();
            }
            throw new ApiException(hataBasligi + ": " + hataDetayi(response), null);
        } catch (IOException e) {
            throw new ApiException(hataBasligi + ": Sunucuya bağlanılamadı. Backend'in çalıştığından emin olun.", e);
        } catch (ApiException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new ApiException(hataBasligi + ": Sunucudan beklenmeyen bir yanıt geldi.", e);
        }
    }

    // Backend hataları {"detail": "..."} biçiminde döner; doğrulama hatalarında detail bir listedir
    private String hataDetayi(Response<?> response) {
        String varsayilan = "Sunucu hatası (" + response.code() + ")";
        try {
            JsonObject govde = RetrofitClient.GSON.fromJson(response.errorBody().string(), JsonObject.class);
            JsonElement detay = govde != null ? govde.get("detail") : null;
            return detay != null && detay.isJsonPrimitive() ? detay.getAsString() : varsayilan;
        } catch (IOException | RuntimeException e) {
            return varsayilan;
        }
    }
}

# Veteriner Stok & Veresiye Takip Sistemi

Bu proje, küçük ölçekli veteriner klinikleri için geliştirilmiş bir stok ve veresiye takip sistemidir.

## Özellikler

- Ürün ve kategori yönetimi
- Stok giriş/çıkış takibi
- Müşteri kayıtları ve borç takibi
- Son kullanma tarihi takibi
- Minimum stok seviyesi uyarıları
- Raporlama sistemi (PDF/Excel)

## Teknolojiler

### Backend
- Python FastAPI
- SQLAlchemy (ORM)
- SQLite veritabanı

### Frontend
- Java (JavaFX)

## Kurulum

1. Gereksinimleri yükleyin:
```bash
pip install -r requirements.txt
```

2. Arayüzü derleyin ve masaüstü kısayolunu oluşturun (Java 22 ve Maven gerekir):
```bash
python kurulum.py
```

Program masaüstündeki **Veteriner Stok Takip** kısayoluyla açılır; pencere kapatılınca backend de kapanır. Arayüz kodu değiştiğinde `kurulum.py` yeniden çalıştırılmalıdır. Sorun olursa ayrıntılar `program.log` dosyasındadır.

### Geliştirme sırasında elle başlatma

```bash
cd backend
python -m uvicorn main:app --port 8081 --reload
```

```bash
cd frontend
mvn javafx:run
```

### Veritabanı ve yedekler

Veriler `backend/veteriner.db` dosyasındadır. Program her açılıp kapandığında, son yedekten beri değişiklik varsa `yedekler/` klasörüne tarihli bir kopya alınır ve en yeni 30 yedek saklanır. Geri yüklemek için programı kapatın, istediğiniz yedeği `backend/veteriner.db` adıyla kopyalayın.

Bilgisayarda [Google Drive programı](https://www.google.com/drive/download/) kuruluysa yedekler ayrıca Drive'daki `Veteriner Stok Takip Yedekleri` klasörüne kopyalanır. Kopyanın alınıp alınmadığı ana ekranın üstünde yazar. Drive bulunamazsa ya da başka bir klasör (USB bellek, OneDrive) isteniyorsa, klasörün yolunu ana klasörde oluşturacağınız `yedek-klasoru.txt` dosyasına yazın, örneğin `E:\Yedekler`. Bu klasör önceden var olmalıdır.

Arayüzün bağlanacağı sunucu adresi `frontend/ayarlar.properties` dosyasından değiştirilebilir.

## API Endpoints

### Kategoriler
- `GET /kategoriler/` - Tüm kategorileri listele
- `POST /kategoriler/` - Yeni kategori ekle
- `GET /kategoriler/{id}` - Kategori detayı

### Ürünler
- `GET /urunler/` - Tüm ürünleri listele
- `POST /urunler/` - Yeni ürün ekle
- `PUT /urunler/{id}` - Ürün güncelle
- `GET /urunler/{id}` - Ürün detayı

### Müşteriler
- `GET /musteriler/` - Tüm müşterileri listele
- `POST /musteriler/` - Yeni müşteri ekle (`borc`: varsa eski borcu)
- `GET /musteriler/{id}` - Müşteri detayı

### Satışlar
- `POST /satislar/` - Yeni satış kaydı
- `GET /satislar/{id}` - Satış detayı
- `POST /satislar/{id}/iptal` - Satışı iptal et (stok geri döner, borç düşer, iade tutarı hesaplanır)

### Stok
- `GET /urunler/{id}/partiler` - Ürünün eldeki partileri
- `POST /stok-girisi/` - Yeni parti ekle
- `POST /stok-cikisi/` - Partiden satış dışı düş (imha, kayıp, sayım farkı)
- `GET /stok-hareketleri/` - Hareket geçmişi

Stok, son kullanma tarihine göre partiler halinde tutulur. Satışta tarihi en yakın parti önce düşer; tarihi geçmiş partiler satılmaz.

### Uyarılar
- `GET /uyarilar/?gun=30` - Kritik stok ve son kullanma tarihi uyarıları

### Raporlar
- `GET /raporlar/{stok|satis|borc}?bicim=pdf|xlsx` - Rapor indir (satış için `baslangic` ve `bitis` tarihleri verilebilir)

## Lisans

Bu proje MIT lisansı altında lisanslanmıştır. Detaylar için [LICENSE](LICENSE) dosyasına bakın.

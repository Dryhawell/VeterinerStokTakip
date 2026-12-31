from pydantic import BaseModel, Field
from typing import Optional, List
from datetime import date, datetime

class KategoriBase(BaseModel):
    ad: str
    aciklama: Optional[str] = None

class KategoriCreate(KategoriBase):
    pass

class Kategori(KategoriBase):
    id: int
    
    class Config:
        from_attributes = True

class UrunBase(BaseModel):
    ad: str
    aciklama: Optional[str] = None
    marka: Optional[str] = None
    birim: Optional[str] = None
    alis_fiyati: float
    satis_fiyati: float
    kritik_stok: int
    kategori_id: int

class UrunCreate(UrunBase):
    # Açılış stoğu; sonraki değişiklikler stok girişi/çıkışı ile yapılır
    stok_miktari: int = Field(ge=0)
    son_kullanma_tarihi: Optional[date] = None

class UrunUpdate(UrunBase):
    pass

class Urun(UrunBase):
    id: int
    stok_miktari: int
    satilabilir_stok: int
    en_yakin_skt: Optional[date] = None
    
    class Config:
        from_attributes = True

class MusteriBase(BaseModel):
    ad: str
    soyad: str
    telefon: Optional[str] = None
    email: Optional[str] = None
    adres: Optional[str] = None
    borc: float = 0.0

class MusteriCreate(MusteriBase):
    # Açılış borcu; satış ya da ödeme başladıktan sonra elle değiştirilemez
    borc: float = Field(default=0.0, ge=0, allow_inf_nan=False)

class Musteri(MusteriBase):
    id: int
    borc_duzenlenebilir: bool

    class Config:
        from_attributes = True

class SatisDetayBase(BaseModel):
    miktar: int
    birim_fiyat: float
    toplam_fiyat: float
    urun_id: int

class SatisDetayCreate(SatisDetayBase):
    miktar: int = Field(gt=0)

class SatisDetay(SatisDetayBase):
    id: int
    satis_id: int
    urun_ad: str

    class Config:
        from_attributes = True

class SatisBase(BaseModel):
    toplam_tutar: float
    odenen_tutar: float
    kalan_tutar: float
    musteri_id: int
    detaylar: List[SatisDetayCreate]

class SatisCreate(SatisBase):
    pass

class SatisIptalCreate(BaseModel):
    neden: Optional[str] = None

class SatisIptali(BaseModel):
    tarih: datetime
    neden: Optional[str] = None
    iade_tutari: float

    class Config:
        from_attributes = True

class Satis(SatisBase):
    id: int
    tarih: datetime
    musteri_adi: str
    iptal: Optional[SatisIptali] = None
    detaylar: List[SatisDetay]

    class Config:
        from_attributes = True

class OdemeBase(BaseModel):
    tutar: float
    aciklama: Optional[str] = None
    musteri_id: int

class OdemeCreate(OdemeBase):
    pass

class Odeme(OdemeBase):
    id: int
    tarih: datetime

    class Config:
        from_attributes = True

class Parti(BaseModel):
    id: int
    urun_id: int
    giris_tarihi: datetime
    son_kullanma_tarihi: Optional[date] = None
    kalan_miktar: int

    class Config:
        from_attributes = True

class StokGirisi(BaseModel):
    urun_id: int
    miktar: int = Field(gt=0)
    son_kullanma_tarihi: Optional[date] = None
    aciklama: Optional[str] = None

class StokCikisi(BaseModel):
    parti_id: int
    miktar: int = Field(gt=0)
    aciklama: Optional[str] = None

class StokHareketi(BaseModel):
    id: int
    tarih: datetime
    urun_id: int
    urun_ad: str
    tur: str
    miktar: int
    son_kullanma_tarihi: Optional[date] = None
    aciklama: Optional[str] = None

    class Config:
        from_attributes = True

class SktUyarisi(BaseModel):
    urun_id: int
    urun_ad: str
    kalan_miktar: int
    son_kullanma_tarihi: date
    kalan_gun: int

class Uyarilar(BaseModel):
    kritik_stok: List[Urun]
    skt: List[SktUyarisi]

class YedekDurumu(BaseModel):
    son_yedek: Optional[datetime] = None
    kopya_klasoru: Optional[str] = None
    kopyalandi: bool

class KritikUrun(BaseModel):
    id: int
    ad: str
    stok: int
    kritikStok: int

class BorcluMusteri(BaseModel):
    ad: str
    soyad: str
    borc: float

class SatisOzet(BaseModel):
    id: int
    tarih: datetime
    toplamTutar: float
    musteriAdi: str

class UrunSatis(BaseModel):
    id: int
    ad: str
    toplamSatis: int

class KategoriOzet(BaseModel):
    ad: str
    urunSayisi: int
    stokDegeri: float

class DashboardSchema(BaseModel):
    toplamSatis: float
    toplamTahsilat: float
    kategoriOzetleri: List[KategoriOzet]
    toplamBorc: float
    gunlukSatis: float
    aylikSatis: float
    kritikUrunler: List[KritikUrun]
    borcluMusteriler: List[BorcluMusteri]
    sonSatislar: List[SatisOzet]
    enCokSatilanUrunler: List[UrunSatis]

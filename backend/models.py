from sqlalchemy import Column, Integer, String, Float, ForeignKey, Date, DateTime
from sqlalchemy.orm import relationship
from database import Base
from datetime import date, datetime

class Kategori(Base):
    __tablename__ = 'kategoriler'

    id = Column(Integer, primary_key=True, index=True)
    ad = Column(String, unique=True, index=True)
    aciklama = Column(String, nullable=True)
    urunler = relationship('Urun', back_populates='kategori')

class Urun(Base):
    __tablename__ = 'urunler'

    id = Column(Integer, primary_key=True, index=True)
    ad = Column(String, index=True)
    aciklama = Column(String, nullable=True)
    marka = Column(String, nullable=True)
    birim = Column(String, nullable=True)
    alis_fiyati = Column(Float)
    satis_fiyati = Column(Float)
    stok_miktari = Column(Integer)
    kritik_stok = Column(Integer)
    kategori_id = Column(Integer, ForeignKey('kategoriler.id'))
    kategori = relationship('Kategori', back_populates='urunler')
    satis_detaylari = relationship('SatisDetay', back_populates='urun')
    partiler = relationship('Parti', back_populates='urun', cascade='all, delete-orphan')
    hareketler = relationship('StokHareketi', back_populates='urun', cascade='all, delete-orphan')

    @property
    def mevcut_partiler(self):
        """Kalanı olan partiler, tarihi en yakın olan önce, tarihsizler sonda."""
        return sorted(
            (p for p in self.partiler if p.kalan_miktar > 0),
            key=lambda p: (p.son_kullanma_tarihi or date.max, p.id or 0)
        )

    @property
    def satilabilir_partiler(self):
        bugun = date.today()
        return [p for p in self.mevcut_partiler if not p.son_kullanma_tarihi or p.son_kullanma_tarihi >= bugun]

    @property
    def satilabilir_stok(self):
        return sum(p.kalan_miktar for p in self.satilabilir_partiler)

    @property
    def en_yakin_skt(self):
        return next((p.son_kullanma_tarihi for p in self.mevcut_partiler), None)

class Parti(Base):
    __tablename__ = 'partiler'

    id = Column(Integer, primary_key=True, index=True)
    giris_tarihi = Column(DateTime, default=datetime.now)
    son_kullanma_tarihi = Column(Date, nullable=True, index=True)
    kalan_miktar = Column(Integer, nullable=False)
    urun_id = Column(Integer, ForeignKey('urunler.id'), nullable=False, index=True)
    urun = relationship('Urun', back_populates='partiler')

class StokHareketi(Base):
    __tablename__ = 'stok_hareketleri'

    id = Column(Integer, primary_key=True, index=True)
    tarih = Column(DateTime, default=datetime.now, index=True)
    tur = Column(String, nullable=False)
    miktar = Column(Integer, nullable=False)  # giriş artı, çıkış eksi
    aciklama = Column(String, nullable=True)
    urun_id = Column(Integer, ForeignKey('urunler.id'), nullable=False, index=True)
    parti_id = Column(Integer, ForeignKey('partiler.id'), nullable=False)
    satis_id = Column(Integer, ForeignKey('satislar.id'), nullable=True)
    urun = relationship('Urun', back_populates='hareketler')
    parti = relationship('Parti')

    @property
    def urun_ad(self):
        return self.urun.ad

    @property
    def son_kullanma_tarihi(self):
        return self.parti.son_kullanma_tarihi

class Musteri(Base):
    __tablename__ = 'musteriler'

    id = Column(Integer, primary_key=True, index=True)
    ad = Column(String, index=True)
    soyad = Column(String, index=True)
    telefon = Column(String, nullable=True)
    email = Column(String, nullable=True)
    adres = Column(String, nullable=True)
    borc = Column(Float, default=0.0)
    satislar = relationship('Satis', back_populates='musteri')
    odemeler = relationship('Odeme', back_populates='musteri')

    @property
    def borc_duzenlenebilir(self):
        """Hiç satışı ve ödemesi yoksa borç yalnızca açılış borcudur, düzeltilebilir."""
        return not self.satislar and not self.odemeler

class Satis(Base):
    __tablename__ = 'satislar'

    id = Column(Integer, primary_key=True, index=True)
    tarih = Column(DateTime, default=datetime.now)
    toplam_tutar = Column(Float)
    odenen_tutar = Column(Float)
    kalan_tutar = Column(Float)
    musteri_id = Column(Integer, ForeignKey('musteriler.id'))
    musteri = relationship('Musteri', back_populates='satislar')
    detaylar = relationship('SatisDetay', back_populates='satis')
    iptal = relationship('SatisIptali', back_populates='satis', uselist=False)

    @property
    def musteri_adi(self):
        return f'{self.musteri.ad} {self.musteri.soyad}'

class SatisIptali(Base):
    __tablename__ = 'satis_iptalleri'

    id = Column(Integer, primary_key=True, index=True)
    tarih = Column(DateTime, default=datetime.now)
    neden = Column(String, nullable=True)
    iade_tutari = Column(Float, nullable=False)  # müşteriye geri verilen para
    satis_id = Column(Integer, ForeignKey('satislar.id'), nullable=False, unique=True)
    satis = relationship('Satis', back_populates='iptal')

class SatisDetay(Base):
    __tablename__ = 'satis_detaylari'

    id = Column(Integer, primary_key=True, index=True)
    miktar = Column(Integer)
    birim_fiyat = Column(Float)
    toplam_fiyat = Column(Float)
    satis_id = Column(Integer, ForeignKey('satislar.id'))
    urun_id = Column(Integer, ForeignKey('urunler.id'))
    satis = relationship('Satis', back_populates='detaylar')
    urun = relationship('Urun', back_populates='satis_detaylari')

    @property
    def urun_ad(self):
        return self.urun.ad

class Odeme(Base):
    __tablename__ = 'odemeler'

    id = Column(Integer, primary_key=True, index=True)
    tarih = Column(DateTime, default=datetime.now)
    tutar = Column(Float)
    aciklama = Column(String, nullable=True)
    musteri_id = Column(Integer, ForeignKey('musteriler.id'))
    musteri = relationship('Musteri', back_populates='odemeler')

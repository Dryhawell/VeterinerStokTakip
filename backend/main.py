import uvicorn
from fastapi import FastAPI, HTTPException, Depends, Response
from fastapi.middleware.cors import CORSMiddleware
from sqlalchemy.orm import Session, selectinload
from sqlalchemy import func
from database import SessionLocal, engine, Base, VERITABANI, YEDEK_KLASORU, YEDEK_AYARI
from yedekleme import yedek_al, yedek_durumu, yedekleri_kopyala
import models
import raporlar
import schemas
import stok
from datetime import datetime, timedelta, date
from typing import List, Literal
import logging
import threading

# Logging ayarları
logging.basicConfig(
    level=logging.DEBUG,
    format='%(asctime)s - %(name)s - %(levelname)s - %(message)s'
)
logger = logging.getLogger(__name__)

# FastAPI uygulamasını oluştur
app = FastAPI(
    title="Veteriner Stok Takip Sistemi API",
    debug=True
)

# CORS ayarları
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"]
)

def yedekle():
    # Yedek alınamaması programın açılmasını ya da kapanmasını engellemesin
    try:
        yedek_al(VERITABANI, YEDEK_KLASORU)
    except Exception:
        logger.exception("Yedek alınamadı")

def yedegi_kopyala():
    try:
        yedekleri_kopyala(YEDEK_KLASORU, YEDEK_AYARI)
    except Exception:
        logger.exception("Yedek ikinci klasöre kopyalanamadı")

@app.on_event("startup")
async def startup_event():
    logger.info("Uygulama başlatılıyor...")
    yedekle()
    # Yavaş bir disk açılışı bekletmesin
    threading.Thread(target=yedegi_kopyala, daemon=True).start()
    try:
        db = SessionLocal()
        stok.acilis_partilerini_olustur(db)
            
        db.close()
        logger.info("Veritabanı bağlantısı başarılı")
    except Exception as e:
        logger.error(f"Veritabanı bağlantı hatası: {e}")
        logger.debug(f"Hata detayları: {str(e.__class__.__name__)}: {str(e)}")
        raise

@app.on_event("shutdown")
async def shutdown_event():
    logger.info("Uygulama kapatılıyor...")
    yedekle()
    yedegi_kopyala()

# Veritabanı tablolarını oluştur
Base.metadata.create_all(bind=engine)

# Veritabanı bağlantısı için dependency
def get_db():
    db = SessionLocal()
    try:
        yield db
    finally:
        db.close()

@app.get('/')
def read_root():
    return {'message': 'Veteriner Stok Takip Sistemi API çalışıyor'}

# Kategori endpoint'leri bulunuyor
@app.get('/yedek-durumu/', response_model=schemas.YedekDurumu)
def get_yedek_durumu():
    return yedek_durumu(YEDEK_KLASORU, YEDEK_AYARI)

@app.post('/kategoriler/', response_model=schemas.Kategori)
def create_kategori(kategori: schemas.KategoriCreate, db: Session = Depends(get_db)):
    db_kategori = models.Kategori(**kategori.dict())
    db.add(db_kategori)
    db.commit()
    db.refresh(db_kategori)
    return db_kategori

@app.get('/kategoriler/', response_model=list[schemas.Kategori])
def read_kategoriler(skip: int = 0, limit: int = 100, db: Session = Depends(get_db)):
    kategoriler = db.query(models.Kategori).offset(skip).limit(limit).all()
    return kategoriler

@app.get('/kategoriler/{kategori_id}', response_model=schemas.Kategori)
def read_kategori(kategori_id: int, db: Session = Depends(get_db)):
    kategori = db.query(models.Kategori).filter(models.Kategori.id == kategori_id).first()
    if kategori is None:
        raise HTTPException(status_code=404, detail='Kategori bulunamadı')
    return kategori

@app.put('/kategoriler/{kategori_id}', response_model=schemas.Kategori)
def update_kategori(kategori_id: int, kategori: schemas.KategoriCreate, db: Session = Depends(get_db)):
    db_kategori = db.query(models.Kategori).filter(models.Kategori.id == kategori_id).first()
    if db_kategori is None:
        raise HTTPException(status_code=404, detail='Kategori bulunamadı')
    
    for key, value in kategori.dict().items():
        setattr(db_kategori, key, value)
    
    db.commit()
    db.refresh(db_kategori)
    return db_kategori

@app.delete('/kategoriler/{kategori_id}')
def delete_kategori(kategori_id: int, db: Session = Depends(get_db)):
    db_kategori = db.query(models.Kategori).filter(models.Kategori.id == kategori_id).first()
    if db_kategori is None:
        raise HTTPException(status_code=404, detail='Kategori bulunamadı')
    
    if len(db_kategori.urunler) > 0:
        raise HTTPException(
            status_code=400, 
            detail='Bu kategoriye ait ürünler bulunmaktadır. Önce ürünleri başka kategoriye taşıyın.'
        )
    
    db.delete(db_kategori)
    db.commit()
    return {'message': 'Kategori başarıyla silindi'}

# Ürün endpointleri bulunuyor
@app.post('/urunler/', response_model=schemas.Urun)
def create_urun(urun: schemas.UrunCreate, db: Session = Depends(get_db)):
    # Kategori kontrolü bulunuyor
    kategori = db.query(models.Kategori).filter(models.Kategori.id == urun.kategori_id).first()
    if not kategori:
        raise HTTPException(status_code=404, detail='Kategori bulunamadı')
    
    db_urun = models.Urun(**urun.dict(exclude={'stok_miktari', 'son_kullanma_tarihi'}), stok_miktari=0)
    db.add(db_urun)
    if urun.stok_miktari > 0:
        stok.stok_ekle(db_urun, urun.stok_miktari, urun.son_kullanma_tarihi, tur='Açılış')
    db.commit()
    db.refresh(db_urun)
    return db_urun

@app.get('/urunler/', response_model=list[schemas.Urun])
def read_urunler(
    skip: int = 0, 
    limit: int = 100,
    kategori_id: int = None,
    kritik_stok: bool = False,
    db: Session = Depends(get_db)
):
    query = db.query(models.Urun).options(selectinload(models.Urun.partiler))
    
    if kategori_id:
        query = query.filter(models.Urun.kategori_id == kategori_id)
    
    if kritik_stok:
        query = query.filter(models.Urun.stok_miktari <= models.Urun.kritik_stok)
    
    urunler = query.offset(skip).limit(limit).all()
    return urunler

@app.get('/urunler/{urun_id}', response_model=schemas.Urun)
def read_urun(urun_id: int, db: Session = Depends(get_db)):
    urun = db.query(models.Urun).filter(models.Urun.id == urun_id).first()
    if urun is None:
        raise HTTPException(status_code=404, detail='Ürün bulunamadı')
    return urun

@app.put('/urunler/{urun_id}', response_model=schemas.Urun)
def update_urun(urun_id: int, urun: schemas.UrunUpdate, db: Session = Depends(get_db)):
    db_urun = db.query(models.Urun).filter(models.Urun.id == urun_id).first()
    if db_urun is None:
        raise HTTPException(status_code=404, detail='Ürün bulunamadı')
    
    # Kategori kontrolü yapar
    if urun.kategori_id != db_urun.kategori_id:
        kategori = db.query(models.Kategori).filter(models.Kategori.id == urun.kategori_id).first()
        if not kategori:
            raise HTTPException(status_code=404, detail='Kategori bulunamadı')
    
    for key, value in urun.dict().items():
        setattr(db_urun, key, value)
    
    db.commit()
    db.refresh(db_urun)
    return db_urun

@app.delete('/urunler/{urun_id}')
def delete_urun(urun_id: int, db: Session = Depends(get_db)):
    db_urun = db.query(models.Urun).filter(models.Urun.id == urun_id).first()
    if db_urun is None:
        raise HTTPException(status_code=404, detail='Ürün bulunamadı')
    
    # Satış kontrolünü üstlenir
    if len(db_urun.satis_detaylari) > 0:
        raise HTTPException(
            status_code=400, 
            detail='Bu ürüne ait satış kayıtları bulunmaktadır. Ürün silinemez.'
        )
    
    db.delete(db_urun)
    db.commit()
    return {'message': 'Ürün başarıyla silindi'}

# Stok endpointleri
@app.get('/urunler/{urun_id}/partiler', response_model=list[schemas.Parti])
def read_partiler(urun_id: int, db: Session = Depends(get_db)):
    return read_urun(urun_id, db).mevcut_partiler

@app.post('/stok-girisi/', response_model=schemas.Parti)
def create_stok_girisi(giris: schemas.StokGirisi, db: Session = Depends(get_db)):
    urun = read_urun(giris.urun_id, db)
    parti = stok.stok_ekle(urun, giris.miktar, giris.son_kullanma_tarihi, giris.aciklama)
    db.commit()
    db.refresh(parti)
    return parti

@app.post('/stok-cikisi/', response_model=schemas.Parti)
def create_stok_cikisi(cikis: schemas.StokCikisi, db: Session = Depends(get_db)):
    parti = db.query(models.Parti).filter(models.Parti.id == cikis.parti_id).first()
    if parti is None:
        raise HTTPException(status_code=404, detail='Parti bulunamadı')
    stok.stok_dus(parti, cikis.miktar, cikis.aciklama)
    db.commit()
    db.refresh(parti)
    return parti

@app.get('/stok-hareketleri/', response_model=list[schemas.StokHareketi])
def read_stok_hareketleri(
    skip: int = 0,
    limit: int = 100,
    urun_id: int = None,
    db: Session = Depends(get_db)
):
    query = db.query(models.StokHareketi).options(
        selectinload(models.StokHareketi.urun), selectinload(models.StokHareketi.parti)
    )
    if urun_id:
        query = query.filter(models.StokHareketi.urun_id == urun_id)
    return query.order_by(models.StokHareketi.id.desc()).offset(skip).limit(limit).all()

# Kritik stok ve son kullanma tarihi uyarıları (tarihi geçenler dahil)
@app.get('/uyarilar/', response_model=schemas.Uyarilar)
def get_uyarilar(gun: int = 30, db: Session = Depends(get_db)):
    bugun = date.today()
    partiler = db.query(models.Parti).options(selectinload(models.Parti.urun)).filter(
        models.Parti.kalan_miktar > 0,
        models.Parti.son_kullanma_tarihi <= bugun + timedelta(days=gun)
    ).order_by(models.Parti.son_kullanma_tarihi).all()
    return {
        'kritik_stok': read_urunler(limit=100000, kritik_stok=True, db=db),
        'skt': [
            {
                'urun_id': p.urun_id,
                'urun_ad': p.urun.ad,
                'kalan_miktar': p.kalan_miktar,
                'son_kullanma_tarihi': p.son_kullanma_tarihi,
                'kalan_gun': (p.son_kullanma_tarihi - bugun).days
            }
            for p in partiler
        ]
    }

# Rapor endpointi
@app.get('/raporlar/{tur}')
def get_rapor(
    tur: Literal['stok', 'satis', 'borc'],
    bicim: Literal['pdf', 'xlsx'] = 'pdf',
    baslangic: date = None,
    bitis: date = None,
    db: Session = Depends(get_db)
):
    if tur == 'stok':
        rapor = raporlar.stok_raporu(db)
    elif tur == 'borc':
        rapor = raporlar.borc_raporu(db)
    else:
        bitis = bitis or date.today()
        baslangic = baslangic or bitis.replace(day=1)
        if baslangic > bitis:
            raise HTTPException(status_code=400, detail='Başlangıç tarihi bitiş tarihinden sonra olamaz')
        rapor = raporlar.satis_raporu(db, baslangic, bitis)
    
    if bicim == 'pdf':
        return Response(raporlar.pdf(rapor), media_type='application/pdf')
    return Response(
        raporlar.excel(rapor),
        media_type='application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
    )

# Müşteri endpointleri bulunuyor
@app.post('/musteriler/', response_model=schemas.Musteri)
def create_musteri(musteri: schemas.MusteriCreate, db: Session = Depends(get_db)):
    db_musteri = models.Musteri(**musteri.dict())
    db.add(db_musteri)
    db.commit()
    db.refresh(db_musteri)
    return db_musteri

@app.get('/musteriler/', response_model=list[schemas.Musteri])
def read_musteriler(
    skip: int = 0, 
    limit: int = 100,
    borclu: bool = False,
    db: Session = Depends(get_db)
):
    query = db.query(models.Musteri)
    
    if borclu:
        query = query.filter(models.Musteri.borc > 0)
    
    musteriler = query.offset(skip).limit(limit).all()
    return musteriler

@app.get('/musteriler/{musteri_id}', response_model=schemas.Musteri)
def read_musteri(musteri_id: int, db: Session = Depends(get_db)):
    musteri = db.query(models.Musteri).filter(models.Musteri.id == musteri_id).first()
    if musteri is None:
        raise HTTPException(status_code=404, detail='Müşteri bulunamadı')
    return musteri

@app.put('/musteriler/{musteri_id}', response_model=schemas.Musteri)
def update_musteri(musteri_id: int, musteri: schemas.MusteriCreate, db: Session = Depends(get_db)):
    db_musteri = db.query(models.Musteri).filter(models.Musteri.id == musteri_id).first()
    if db_musteri is None:
        raise HTTPException(status_code=404, detail='Müşteri bulunamadı')
    
    veriler = musteri.dict()
    if not db_musteri.borc_duzenlenebilir:
        # Satış ya da ödeme başladıktan sonra borç yalnızca onlarla değişir
        del veriler['borc']
    for key, value in veriler.items():
        setattr(db_musteri, key, value)
    
    db.commit()
    db.refresh(db_musteri)
    return db_musteri

@app.delete('/musteriler/{musteri_id}')
def delete_musteri(musteri_id: int, db: Session = Depends(get_db)):
    db_musteri = db.query(models.Musteri).filter(models.Musteri.id == musteri_id).first()
    if db_musteri is None:
        raise HTTPException(status_code=404, detail='Müşteri bulunamadı')
    
    # Satış ve ödeme kontrolü
    if len(db_musteri.satislar) > 0 or len(db_musteri.odemeler) > 0:
        raise HTTPException(
            status_code=400, 
            detail='Bu müşteriye ait satış veya ödeme kayıtları bulunmaktadır. Müşteri silinemez.'
        )
    
    db.delete(db_musteri)
    db.commit()
    return {'message': 'Müşteri başarıyla silindi'}

# Satış endpointleri bulunuyor
@app.post('/satislar/', response_model=schemas.Satis)
def create_satis(satis: schemas.SatisCreate, db: Session = Depends(get_db)):
    # Müşteriyi kontrol et
    musteri = db.query(models.Musteri).filter(models.Musteri.id == satis.musteri_id).first()
    if not musteri:
        raise HTTPException(status_code=404, detail='Müşteri bulunamadı')
    
    # Satış kaydını oluştur
    db_satis = models.Satis(
        musteri_id=satis.musteri_id,
        toplam_tutar=satis.toplam_tutar,
        odenen_tutar=satis.odenen_tutar,
        kalan_tutar=satis.toplam_tutar - satis.odenen_tutar,
        tarih=datetime.now()
    )
    db.add(db_satis)
    db.flush()  # IDyi almak için flush yapıyoruz
    
    # Satış detaylarını ekle ve stok kontrolü yap
    for detay in satis.detaylar:
        urun = db.query(models.Urun).filter(models.Urun.id == detay.urun_id).first()
        if not urun:
            raise HTTPException(status_code=404, detail=f'Ürün bulunamadı: {detay.urun_id}')
        
        # Stoğu, tarihi en yakın partiden başlayarak düşer; yetersizse hata verir
        stok.satis_dus(urun, detay.miktar, db_satis.id)
        
        # Satış detayını ekledik
        db_detay = models.SatisDetay(
            satis_id=db_satis.id,
            urun_id=detay.urun_id,
            miktar=detay.miktar,
            birim_fiyat=detay.birim_fiyat,
            toplam_fiyat=detay.miktar * detay.birim_fiyat
        )
        db.add(db_detay)
    
    # Müşteri borcunu günceller
    if db_satis.kalan_tutar > 0:
        musteri.borc = round(musteri.borc + db_satis.kalan_tutar, 2)
    
    db.commit()
    db.refresh(db_satis)
    return db_satis

@app.get('/satislar/', response_model=list[schemas.Satis])
def read_satislar(
    skip: int = 0, 
    limit: int = 100, 
    musteri_id: int = None,
    baslangic_tarihi: datetime = None,
    bitis_tarihi: datetime = None,
    db: Session = Depends(get_db)
):
    query = db.query(models.Satis).options(
        selectinload(models.Satis.musteri),
        selectinload(models.Satis.iptal),
        selectinload(models.Satis.detaylar).selectinload(models.SatisDetay.urun)
    )
    
    if musteri_id:
        query = query.filter(models.Satis.musteri_id == musteri_id)
    
    if baslangic_tarihi:
        query = query.filter(models.Satis.tarih >= baslangic_tarihi)
    
    if bitis_tarihi:
        query = query.filter(models.Satis.tarih <= bitis_tarihi)
    
    satislar = query.order_by(models.Satis.tarih.desc()).offset(skip).limit(limit).all()
    return satislar

@app.get('/satislar/{satis_id}', response_model=schemas.Satis)
def read_satis(satis_id: int, db: Session = Depends(get_db)):
    satis = db.query(models.Satis).filter(models.Satis.id == satis_id).first()
    if satis is None:
        raise HTTPException(status_code=404, detail='Satış bulunamadı')
    return satis

@app.post('/satislar/{satis_id}/iptal', response_model=schemas.Satis)
def iptal_satis(satis_id: int, iptal: schemas.SatisIptalCreate, db: Session = Depends(get_db)):
    satis = read_satis(satis_id, db)
    if satis.iptal:
        raise HTTPException(status_code=400, detail='Bu satış zaten iptal edilmiş')
    
    stok.satis_geri_al(db, satis)
    
    # Veresiye kısmı borçtan düşülür; borcun o kısmı sonradan ödendiyse para iade edilir
    musteri = satis.musteri
    borctan_dusulen = min(satis.kalan_tutar, musteri.borc)
    musteri.borc = round(musteri.borc - borctan_dusulen, 2)
    satis.iptal = models.SatisIptali(
        neden=iptal.neden,
        iade_tutari=round(satis.toplam_tutar - borctan_dusulen, 2)
    )
    db.commit()
    db.refresh(satis)
    return satis

# Ödeme endpointleri bulunuyor
@app.post('/odemeler/', response_model=schemas.Odeme)
def create_odeme(odeme: schemas.OdemeCreate, db: Session = Depends(get_db)):
    # Müşteriyi kontrol etmeye yarar
    musteri = db.query(models.Musteri).filter(models.Musteri.id == odeme.musteri_id).first()
    if not musteri:
        raise HTTPException(status_code=404, detail='Müşteri bulunamadı')
    
    if odeme.tutar <= 0:
        raise HTTPException(status_code=400, detail='Ödeme tutarı 0\'dan büyük olmalıdır')
    
    if odeme.tutar > musteri.borc:
        raise HTTPException(
            status_code=400, 
            detail=f'Ödeme tutarı müşteri borcundan büyük olamaz. Mevcut borç: {musteri.borc}'
        )
    
    # Ödeme kaydını oluştur
    db_odeme = models.Odeme(
        musteri_id=odeme.musteri_id,
        tutar=odeme.tutar,
        aciklama=odeme.aciklama,
        tarih=datetime.now()
    )
    db.add(db_odeme)
    
    # Müşteri borcunu günceller
    musteri.borc = round(musteri.borc - odeme.tutar, 2)
    
    db.commit()
    db.refresh(db_odeme)
    return db_odeme

@app.get('/odemeler/', response_model=list[schemas.Odeme])
def read_odemeler(
    skip: int = 0, 
    limit: int = 100, 
    musteri_id: int = None,
    baslangic_tarihi: datetime = None,
    bitis_tarihi: datetime = None,
    db: Session = Depends(get_db)
):
    query = db.query(models.Odeme)
    
    if musteri_id:
        query = query.filter(models.Odeme.musteri_id == musteri_id)
    
    if baslangic_tarihi:
        query = query.filter(models.Odeme.tarih >= baslangic_tarihi)
    
    if bitis_tarihi:
        query = query.filter(models.Odeme.tarih <= bitis_tarihi)
    
    odemeler = query.order_by(models.Odeme.tarih.desc()).offset(skip).limit(limit).all()
    return odemeler

# Dashboard endpointini verir
@app.get('/dashboard/', response_model=schemas.DashboardSchema)
def get_dashboard(db: Session = Depends(get_db)):
    # Kritik stok seviyesindeki ürünler
    kritik_urunler = db.query(models.Urun).filter(
        models.Urun.stok_miktari <= models.Urun.kritik_stok
    ).all()
    
    # Toplam borç durumunu gösterir
    toplam_borc = db.query(func.sum(models.Musteri.borc)).scalar() or 0
    
    # İptal edilen satışlar toplamlara girmez
    gecerli = ~models.Satis.iptal.has()
    
    # Günlük satış toplamını gösterir 
    bugun = datetime.now().date()
    gunluk_satis = db.query(func.sum(models.Satis.toplam_tutar)).filter(
        func.date(models.Satis.tarih) == bugun,
        gecerli
    ).scalar() or 0
    
    # Aylık satış toplamını gösterir
    ay_basi = datetime(bugun.year, bugun.month, 1).date()
    aylik_satis = db.query(func.sum(models.Satis.toplam_tutar)).filter(
        func.date(models.Satis.tarih) >= ay_basi,
        gecerli
    ).scalar() or 0
    
    # Son satışlar bulunuyor
    son_satislar = db.query(models.Satis).filter(gecerli).order_by(
        models.Satis.tarih.desc()
    ).limit(5).all()
    
    # En çok satılan ürünler (son 30 gün için geçerlidir.)
    otuz_gun_once = datetime.now() - timedelta(days=30)
    en_cok_satilan_urunler = db.query(
        models.Urun.id,
        models.Urun.ad,
        func.sum(models.SatisDetay.miktar).label('toplam_satis')
    ).join(
        models.SatisDetay
    ).join(
        models.Satis
    ).filter(
        models.Satis.tarih >= otuz_gun_once,
        gecerli
    ).group_by(
        models.Urun.id
    ).order_by(
        func.sum(models.SatisDetay.miktar).desc()
    ).limit(5).all()
    
    # Borçlu müşteriler
    borclu_musteriler = db.query(models.Musteri).filter(
        models.Musteri.borc > 0
    ).order_by(models.Musteri.borc.desc()).limit(10).all()
    
    # Genel toplamlar
    toplam_satis = db.query(func.sum(models.Satis.toplam_tutar)).filter(gecerli).scalar() or 0
    # Tahsilat: satış anında ödenenler + sonradan alınan ödemeler - iptallerde iade edilenler
    toplam_tahsilat = (
        (db.query(func.sum(models.Satis.odenen_tutar)).scalar() or 0)
        + (db.query(func.sum(models.Odeme.tutar)).scalar() or 0)
        - (db.query(func.sum(models.SatisIptali.iade_tutari)).scalar() or 0)
    )
    
    # Kategori bazında ürün sayısı ve alış fiyatı üzerinden stok değeri
    kategori_ozetleri = db.query(
        models.Kategori.ad,
        func.count(models.Urun.id),
        func.coalesce(func.sum(models.Urun.stok_miktari * models.Urun.alis_fiyati), 0)
    ).outerjoin(models.Urun).group_by(models.Kategori.id).order_by(models.Kategori.ad).all()
    
    return {
        'toplamSatis': toplam_satis,
        'toplamTahsilat': toplam_tahsilat,
        'kategoriOzetleri': [
            {'ad': ad, 'urunSayisi': urun_sayisi, 'stokDegeri': stok_degeri}
            for ad, urun_sayisi, stok_degeri in kategori_ozetleri
        ],
        'kritikUrunler': [
            {
                'id': urun.id,
                'ad': urun.ad,
                'stok': urun.stok_miktari,
                'kritikStok': urun.kritik_stok
            }
            for urun in kritik_urunler
        ],
        'toplamBorc': toplam_borc,
        'gunlukSatis': gunluk_satis,
        'aylikSatis': aylik_satis,
        'borcluMusteriler': [
            {
                'ad': musteri.ad,
                'soyad': musteri.soyad,
                'borc': musteri.borc
            }
            for musteri in borclu_musteriler
        ],
        'sonSatislar': [
            {
                'id': satis.id,
                'tarih': satis.tarih,
                'toplamTutar': satis.toplam_tutar,
                'musteriAdi': f'{satis.musteri.ad} {satis.musteri.soyad}'
            }
            for satis in son_satislar
        ],
        'enCokSatilanUrunler': [
            {
                'id': urun_id,
                'ad': urun_ad,
                'toplamSatis': toplam_satis
            }
            for urun_id, urun_ad, toplam_satis in en_cok_satilan_urunler
        ]
    }

if __name__ == "__main__":
    # Uvicorn yapılandırması
    config = uvicorn.Config(
        app=app,
        host="127.0.0.1",
        port=8081,
        reload=True,
        reload_dirs=["backend"],
        log_level="debug",
        access_log=True,
        workers=1
    )
    server = uvicorn.Server(config)
    try:
        logger.info("Sunucu başlatılıyor...")
        server.run()
    except Exception as e:
        logger.error(f"Sunucu hatası: {e}")
        raise
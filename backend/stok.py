"""Parti bazlı stok işlemleri.

Kural: Urun.stok_miktari her zaman partilerin kalan miktarlarının toplamıdır ve
her değişiklik bir StokHareketi kaydı bırakır. Stok yalnızca buradan değiştirilir.
Fonksiyonlar commit etmez; işlemi çağıran taraf tamamlar.
"""
from datetime import date

from fastapi import HTTPException
from sqlalchemy.orm import Session

import models


def _hareket(urun, parti, tur, miktar, aciklama=None, satis_id=None):
    urun.stok_miktari += miktar
    parti.kalan_miktar += miktar
    urun.hareketler.append(models.StokHareketi(
        parti=parti, tur=tur, miktar=miktar, aciklama=aciklama, satis_id=satis_id
    ))


def stok_ekle(urun, miktar: int, skt: date = None, aciklama: str = None, tur: str = 'Giriş'):
    if skt and skt < date.today():
        raise HTTPException(status_code=400, detail='Son kullanma tarihi geçmiş ürün stoğa eklenemez')
    parti = models.Parti(son_kullanma_tarihi=skt, kalan_miktar=0)
    urun.partiler.append(parti)
    _hareket(urun, parti, tur, miktar, aciklama)
    return parti


def stok_dus(parti, miktar: int, aciklama: str = None):
    """Belirli bir partiden satış dışı çıkış (imha, kayıp, sayım farkı)."""
    if miktar > parti.kalan_miktar:
        raise HTTPException(
            status_code=400,
            detail=f'Bu partide {parti.kalan_miktar} adet var, {miktar} adet düşülemez'
        )
    _hareket(parti.urun, parti, 'Çıkış', -miktar, aciklama)


def satis_dus(urun, miktar: int, satis_id: int):
    """Satışı, tarihi en yakın partiden başlayarak düşer. Tarihi geçmiş partiler satılmaz."""
    if urun.satilabilir_stok < miktar:
        gecmis = urun.stok_miktari - urun.satilabilir_stok
        ek = f' ({gecmis} adedin son kullanma tarihi geçmiş)' if gecmis else ''
        raise HTTPException(
            status_code=400,
            detail=f'Yetersiz stok. Ürün: {urun.ad}, Satılabilir: {urun.satilabilir_stok}{ek}, İstenen: {miktar}'
        )
    for parti in urun.satilabilir_partiler:
        if miktar == 0:
            break
        dusulecek = min(parti.kalan_miktar, miktar)
        _hareket(urun, parti, 'Satış', -dusulecek, satis_id=satis_id)
        miktar -= dusulecek


def satis_geri_al(db: Session, satis):
    """İptal edilen satışın ürünlerini çıktıkları partilere geri koyar."""
    hareketler = db.query(models.StokHareketi).filter(
        models.StokHareketi.satis_id == satis.id, models.StokHareketi.tur == 'Satış'
    ).all()
    for h in hareketler:
        _hareket(h.urun, h.parti, 'İptal', -h.miktar, 'Satış iptali', satis.id)
    if not hareketler:
        # Parti takibinden önceki satış: hangi partiden çıktığı bilinmiyor
        for detay in satis.detaylar:
            stok_ekle(detay.urun, detay.miktar, aciklama='Satış iptali', tur='İptal')


def acilis_partilerini_olustur(db: Session):
    """Parti takibinden önce girilmiş stokları tarihsiz birer partiye aktarır."""
    for urun in db.query(models.Urun).filter(models.Urun.stok_miktari > 0, ~models.Urun.hareketler.any()):
        miktar, urun.stok_miktari = urun.stok_miktari, 0
        stok_ekle(urun, miktar, aciklama='Mevcut stok aktarımı', tur='Açılış')
    db.commit()

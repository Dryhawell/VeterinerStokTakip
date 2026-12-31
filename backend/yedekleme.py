import logging
import os
import shutil
import sqlite3
import string
import threading
from contextlib import closing
from datetime import datetime
from pathlib import Path

logger = logging.getLogger(__name__)

SAKLANACAK_YEDEK = 30
KOPYA_KLASOR_ADI = 'Veteriner Stok Takip Yedekleri'
DRIVE_ADLARI = ('My Drive', "Drive'ım", 'Drive’ım')

# Açılıştaki kopyalama arka planda sürerken kapanış ya da durum sorgusu araya girmesin
_kilit = threading.Lock()


def yedek_al(veritabani: Path, klasor: Path):
    """Veritabanının tarihli kopyasını alır, en yeni 30 yedeği saklar.

    Son yedekten beri değişiklik yoksa yeni kopya almaz; böylece programı sık
    açıp kapatmak eski yedekleri listeden düşürmez.
    """
    if not veritabani.exists():
        return None

    klasor.mkdir(parents=True, exist_ok=True)
    yedekler = sorted(klasor.glob('veteriner-*.db'))
    if yedekler and veritabani.stat().st_mtime <= yedekler[-1].stat().st_mtime:
        return None

    hedef = klasor / f'veteriner-{datetime.now():%Y-%m-%d_%H%M%S}.db'
    gecici = hedef.with_suffix('.tmp')
    with closing(sqlite3.connect(veritabani)) as kaynak, closing(sqlite3.connect(gecici)) as kopya:
        kaynak.backup(kopya)
    os.replace(gecici, hedef)
    logger.info(f'Yedek alındı: {hedef}')

    for eski in sorted(klasor.glob('veteriner-*.db'))[:-SAKLANACAK_YEDEK]:
        eski.unlink()
    return hedef


def ikinci_klasor(ayar_dosyasi: Path):
    """Yedeklerin ikinci kopyasının konacağı klasör; yoksa None.

    Ayar dosyasında bir klasör yazıyorsa o, yazmıyorsa bilgisayardaki Google Drive kullanılır.
    """
    if ayar_dosyasi.exists():
        secilen = ayar_dosyasi.read_text(encoding='utf-8-sig').strip().strip('"')
        if secilen:
            return Path(secilen) / KOPYA_KLASOR_ADI
    kokler = [Path(f'{harf}:/') for harf in string.ascii_uppercase[2:]] + [Path.home()]
    for kok in kokler:
        for ad in DRIVE_ADLARI:
            if os.path.isdir(kok / ad):
                return kok / ad / KOPYA_KLASOR_ADI
    return None


def yedekleri_kopyala(klasor: Path, ayar_dosyasi: Path):
    """İkinci klasörde eksik olan yedekleri tamamlar, orada da en yeni 30 yedeği saklar."""
    with _kilit:
        hedef = ikinci_klasor(ayar_dosyasi)
        if hedef is None:
            return
        if not hedef.parent.is_dir():
            logger.warning(f'Yedek klasörüne ulaşılamıyor: {hedef.parent}')
            return
        hedef.mkdir(exist_ok=True)
        yereller = {y.name: y for y in klasor.glob('veteriner-*.db')}
        kopyalar = {y.name for y in hedef.glob('veteriner-*.db')}
        kalacak = set(sorted(yereller.keys() | kopyalar)[-SAKLANACAK_YEDEK:])
        for ad in sorted(kalacak - kopyalar):
            gecici = hedef / f'{ad}.tmp'
            shutil.copyfile(yereller[ad], gecici)
            os.replace(gecici, hedef / ad)
            logger.info(f'Yedek kopyalandı: {hedef / ad}')
        for ad in kopyalar - kalacak:
            (hedef / ad).unlink()


def yedek_durumu(klasor: Path, ayar_dosyasi: Path):
    with _kilit:
        yedekler = sorted(klasor.glob('veteriner-*.db'))
        hedef = ikinci_klasor(ayar_dosyasi)
        return {
            'son_yedek': datetime.fromtimestamp(yedekler[-1].stat().st_mtime) if yedekler else None,
            'kopya_klasoru': str(hedef) if hedef else None,
            'kopyalandi': bool(hedef and yedekler and (hedef / yedekler[-1].name).exists()),
        }

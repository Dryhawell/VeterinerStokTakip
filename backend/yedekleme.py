import logging
import os
import sqlite3
from contextlib import closing
from datetime import datetime
from pathlib import Path

logger = logging.getLogger(__name__)

SAKLANACAK_YEDEK = 30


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

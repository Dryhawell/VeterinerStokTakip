"""Programı tek tıkla açar: backend'i ve arayüzü başlatır, arayüz kapanınca ikisini de kapatır."""
import ctypes
import json
import msvcrt
import os
import shutil
import subprocess
import sys
import threading
import time
import urllib.request
from pathlib import Path
from urllib.parse import urlparse

KOK = Path(__file__).resolve().parent
FRONTEND = KOK / 'frontend'
GUNLUK = KOK / 'program.log'


class BaslatmaHatasi(Exception):
    pass


def mesaj(metin, hata=True):
    ctypes.windll.user32.MessageBoxW(None, metin, 'Veteriner Stok Takip', 0x10 if hata else 0x40)


def sunucu_adresi():
    dosya = FRONTEND / 'ayarlar.properties'
    if dosya.exists():
        for satir in dosya.read_text(encoding='utf-8').splitlines():
            anahtar, _, deger = satir.partition('=')
            if anahtar.strip() == 'sunucu.adresi' and deger.strip():
                return deger.strip()
    return 'http://127.0.0.1:8081/'


def backend_calisiyor(adres):
    try:
        with urllib.request.urlopen(adres, timeout=1) as yanit:
            return 'Veteriner' in json.load(yanit).get('message', '')
    except (OSError, ValueError, AttributeError):
        return False


def backend_baslat(port):
    sys.path.insert(0, str(KOK / 'backend'))
    import uvicorn
    from main import app

    sunucu = uvicorn.Server(uvicorn.Config(app, host='127.0.0.1', port=port, log_level='info'))
    is_parcacigi = threading.Thread(target=sunucu.run, daemon=True)
    is_parcacigi.start()
    son = time.monotonic() + 30
    while not sunucu.started:
        if not is_parcacigi.is_alive() or time.monotonic() > son:
            raise BaslatmaHatasi(f'Backend başlatılamadı. {port} portunu başka bir program kullanıyor olabilir.')
        time.sleep(0.1)
    return sunucu, is_parcacigi


def arayuzu_calistir():
    javaw = shutil.which('javaw')
    if not javaw:
        raise BaslatmaHatasi('Java bulunamadı. Java 22 veya üzeri kurulu olmalı.')
    if not (FRONTEND / 'target/classes/module-info.class').exists() or not (FRONTEND / 'target/lib').is_dir():
        raise BaslatmaHatasi('Arayüz henüz hazırlanmamış. Önce "python kurulum.py" komutunu çalıştırın.')
    yol = os.pathsep.join(['target/classes', 'target/lib'])
    kod = subprocess.run(
        [javaw, '-p', yol, '-m', 'com.veteriner/com.veteriner.MainApp'],
        cwd=FRONTEND, stdout=sys.stdout, stderr=sys.stderr,
    ).returncode
    if kod != 0:
        raise BaslatmaHatasi('Arayüz beklenmedik şekilde kapandı.')


def calistir():
    adres = sunucu_adresi()
    url = urlparse(adres)
    sunucu = None
    # Adres başka bir bilgisayarı gösteriyorsa backend orada çalışır
    if url.hostname in ('127.0.0.1', 'localhost') and not backend_calisiyor(adres):
        sunucu, is_parcacigi = backend_baslat(url.port or 80)
    try:
        arayuzu_calistir()
    finally:
        if sunucu:
            sunucu.should_exit = True
            is_parcacigi.join(10)


def main():
    kilit = open(KOK / '.program.lock', 'w')
    try:
        msvcrt.locking(kilit.fileno(), msvcrt.LK_NBLCK, 1)
    except OSError:
        mesaj('Program zaten açık.', hata=False)
        return

    # pythonw altında konsol yoktur; tüm çıktı günlük dosyasına yazılır
    sys.stdout = sys.stderr = open(GUNLUK, 'w', encoding='utf-8', buffering=1)
    try:
        calistir()
    except BaslatmaHatasi as e:
        print(e)
        mesaj(f'{e}\n\nAyrıntılar: {GUNLUK}')
    except Exception as e:
        import traceback
        traceback.print_exc()
        mesaj(f'Program başlatılamadı: {e}\n\nAyrıntılar: {GUNLUK}')


if __name__ == '__main__':
    main()

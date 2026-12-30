"""Arayüzü derler ve masaüstüne kısayol koyar. Arayüz kodu her değiştiğinde yeniden çalıştırın."""
import os
import shutil
import subprocess
import sys
from pathlib import Path

KOK = Path(__file__).resolve().parent

KISAYOL_KOMUTU = """
$ErrorActionPreference = 'Stop'
$yol = Join-Path ([Environment]::GetFolderPath('Desktop')) 'Veteriner Stok Takip.lnk'
$k = (New-Object -ComObject WScript.Shell).CreateShortcut($yol)
$k.TargetPath = $env:KISAYOL_HEDEF
$k.Arguments = '"' + $env:KISAYOL_BETIK + '"'
$k.WorkingDirectory = $env:KISAYOL_KLASOR
$k.Save()
Write-Output $yol
"""


def kutuphaneleri_kur():
    subprocess.run(
        [sys.executable, '-m', 'pip', 'install', '-q', '--disable-pip-version-check',
         '-r', str(KOK / 'requirements.txt')], check=True,
    )


def arayuzu_derle():
    mvn = shutil.which('mvn')
    if not mvn:
        sys.exit('Maven bulunamadı.')
    # Artık kullanılmayan kütüphanelerin eski kopyaları kalmasın
    shutil.rmtree(KOK / 'frontend/target/lib', ignore_errors=True)
    subprocess.run(
        [mvn, '-q', '-B', 'compile', 'dependency:copy-dependencies',
         '-DoutputDirectory=target/lib', '-DincludeScope=runtime'],
        cwd=KOK / 'frontend', check=True,
    )


def kisayol_olustur():
    ortam = dict(
        os.environ,
        KISAYOL_HEDEF=str(Path(sys.executable).with_name('pythonw.exe')),
        KISAYOL_BETIK=str(KOK / 'baslat.pyw'),
        KISAYOL_KLASOR=str(KOK),
    )
    subprocess.run(['powershell', '-NoProfile', '-Command', KISAYOL_KOMUTU], env=ortam, check=True)


if __name__ == '__main__':
    print('Python kütüphaneleri denetleniyor...', flush=True)
    kutuphaneleri_kur()
    print('Arayüz derleniyor...', flush=True)
    arayuzu_derle()
    if '--kisayolsuz' not in sys.argv:
        print('Kısayol oluşturuluyor...', flush=True)
        kisayol_olustur()
    print('Kurulum tamamlandı.')

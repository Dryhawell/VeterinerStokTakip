from pathlib import Path

from sqlalchemy import create_engine
from sqlalchemy.ext.declarative import declarative_base
from sqlalchemy.orm import sessionmaker

# Program hangi klasörden başlatılırsa başlatılsın aynı dosya kullanılır
VERITABANI = Path(__file__).resolve().parent / 'veteriner.db'
YEDEK_KLASORU = VERITABANI.parent.parent / 'yedekler'
# İsteğe bağlı: yedeklerin ikinci kopyası için Google Drive yerine kullanılacak klasör
YEDEK_AYARI = VERITABANI.parent.parent / 'yedek-klasoru.txt'

SQLALCHEMY_DATABASE_URL = f'sqlite:///{VERITABANI.as_posix()}'

engine = create_engine(
    SQLALCHEMY_DATABASE_URL, connect_args={'check_same_thread': False}
)

SessionLocal = sessionmaker(autocommit=False, autoflush=False, bind=engine)

Base = declarative_base()

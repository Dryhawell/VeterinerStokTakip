"""Stok, satış ve borç raporlarının PDF ve Excel çıktıları."""
from datetime import date, datetime
from io import BytesIO
from xml.sax.saxutils import escape

from openpyxl import Workbook
from openpyxl.styles import Font, PatternFill
from openpyxl.utils import get_column_letter
from reportlab.lib import colors
from reportlab.lib.pagesizes import A4, landscape
from reportlab.lib.styles import ParagraphStyle
from reportlab.lib.units import mm
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont
from reportlab.platypus import Paragraph, SimpleDocTemplate, Spacer, Table, TableStyle
from sqlalchemy import func
from sqlalchemy.orm import Session, selectinload

import models


class Rapor:
    def __init__(self, baslik, sutunlar, genislikler, satirlar, toplam):
        self.baslik = baslik
        self.sutunlar = sutunlar
        self.genislikler = genislikler  # oransal
        self.satirlar = satirlar
        self.toplam = toplam


def stok_raporu(db: Session) -> Rapor:
    urunler = db.query(models.Urun).options(
        selectinload(models.Urun.partiler), selectinload(models.Urun.kategori)
    ).order_by(models.Urun.ad).all()
    satirlar = [
        [u.ad, u.kategori.ad if u.kategori else '', u.birim or '', u.stok_miktari, u.kritik_stok,
         u.alis_fiyati, u.satis_fiyati, u.stok_miktari * u.alis_fiyati, u.en_yakin_skt]
        for u in urunler
    ]
    toplam = ['TOPLAM', '', '', sum(s[3] for s in satirlar), '', '', '', float(sum(s[7] for s in satirlar)), '']
    return Rapor(
        'Stok Durumu Raporu',
        ['Ürün', 'Kategori', 'Birim', 'Stok', 'Kritik', 'Alış', 'Satış', 'Stok Değeri', 'En Yakın SKT'],
        [26, 16, 9, 7, 7, 10, 10, 13, 12], satirlar, toplam
    )


def satis_raporu(db: Session, baslangic: date, bitis: date) -> Rapor:
    satislar = db.query(models.Satis).options(
        selectinload(models.Satis.musteri),
        selectinload(models.Satis.detaylar).selectinload(models.SatisDetay.urun)
    ).filter(
        func.date(models.Satis.tarih) >= baslangic,
        func.date(models.Satis.tarih) <= bitis,
        ~models.Satis.iptal.has()
    ).order_by(models.Satis.tarih).all()
    satirlar = [
        [s.tarih, f'{s.musteri.ad} {s.musteri.soyad}',
         ', '.join(f'{d.miktar} x {d.urun.ad}' for d in s.detaylar),
         s.toplam_tutar, s.odenen_tutar, s.kalan_tutar]
        for s in satislar
    ]
    toplam = ['TOPLAM', '', f'{len(satirlar)} satış'] + [float(sum(s[i] for s in satirlar)) for i in (3, 4, 5)]
    return Rapor(
        f'Satış Raporu ({baslangic:%d.%m.%Y} - {bitis:%d.%m.%Y})',
        ['Tarih', 'Müşteri', 'Ürünler', 'Tutar', 'Peşin Ödenen', 'Veresiye'],
        [14, 20, 36, 11, 12, 11], satirlar, toplam
    )


def borc_raporu(db: Session) -> Rapor:
    son_odemeler = dict(
        db.query(models.Odeme.musteri_id, func.max(models.Odeme.tarih)).group_by(models.Odeme.musteri_id)
    )
    musteriler = db.query(models.Musteri).filter(models.Musteri.borc > 0).order_by(models.Musteri.borc.desc()).all()
    satirlar = [
        [f'{m.ad} {m.soyad}', m.telefon or '', son_odemeler.get(m.id), m.borc]
        for m in musteriler
    ]
    toplam = ['TOPLAM', f'{len(satirlar)} müşteri', '', float(sum(s[3] for s in satirlar))]
    return Rapor(
        'Müşteri Borç Raporu', ['Müşteri', 'Telefon', 'Son Ödeme', 'Borç'], [40, 22, 20, 18], satirlar, toplam
    )


def _metin(deger):
    if deger is None:
        return ''
    if isinstance(deger, datetime):
        return f'{deger:%d.%m.%Y %H:%M}'
    if isinstance(deger, date):
        return f'{deger:%d.%m.%Y}'
    if isinstance(deger, float):
        return f'{deger:,.2f}'.translate(str.maketrans(',.', '.,'))
    return str(deger)


def excel(rapor: Rapor) -> bytes:
    kitap = Workbook()
    sayfa = kitap.active
    sayfa.title = 'Rapor'
    sayfa.append([rapor.baslik])
    sayfa.append([f'Oluşturulma: {datetime.now():%d.%m.%Y %H:%M}'])
    sayfa['A1'].font = Font(bold=True, size=14)
    sayfa.append([])
    for satir in [rapor.sutunlar, *rapor.satirlar, rapor.toplam]:
        no = sayfa.max_row + 1 if sayfa.max_row > 3 else 4
        for sutun, deger in enumerate(satir, 1):
            hucre = sayfa.cell(no, sutun, deger)
            if isinstance(deger, str):
                hucre.data_type = 's'  # "=" ile başlayan adlar formül sayılmasın
            elif isinstance(deger, float):
                hucre.number_format = '#,##0.00'
            elif isinstance(deger, datetime):
                hucre.number_format = 'dd.mm.yyyy hh:mm'
            elif isinstance(deger, date):
                hucre.number_format = 'dd.mm.yyyy'
    for no in (4, sayfa.max_row):
        for hucre in sayfa[no]:
            hucre.font = Font(bold=True)
            hucre.fill = PatternFill('solid', fgColor='DDEBF7')
    for sutun, genislik in enumerate(rapor.genislikler, 1):
        sayfa.column_dimensions[get_column_letter(sutun)].width = max(12, genislik * 1.2)
    sayfa.freeze_panes = 'A5'
    cikti = BytesIO()
    kitap.save(cikti)
    return cikti.getvalue()


def _yazi_tipleri():
    # Yerleşik PDF yazı tiplerinde ğ, ş, ı, İ harfleri yok
    if 'Arial' not in pdfmetrics.getRegisteredFontNames():
        pdfmetrics.registerFont(TTFont('Arial', 'C:/Windows/Fonts/arial.ttf'))
        pdfmetrics.registerFont(TTFont('Arial-Bold', 'C:/Windows/Fonts/arialbd.ttf'))


def pdf(rapor: Rapor) -> bytes:
    _yazi_tipleri()
    cikti = BytesIO()
    belge = SimpleDocTemplate(
        cikti, pagesize=landscape(A4), title=rapor.baslik,
        leftMargin=12 * mm, rightMargin=12 * mm, topMargin=12 * mm, bottomMargin=14 * mm
    )
    normal = ParagraphStyle('normal', fontName='Arial', fontSize=8.5, leading=11)
    kalin = ParagraphStyle('kalin', parent=normal, fontName='Arial-Bold')
    baslik = ParagraphStyle('baslik', parent=kalin, fontSize=15, leading=20)

    def hucreler(satir, stil):
        sag = ParagraphStyle('sag', parent=stil, alignment=2)
        return [
            Paragraph(escape(_metin(d)), sag if isinstance(d, (int, float)) else stil) for d in satir
        ]

    birim = belge.width / sum(rapor.genislikler)
    tablo = Table(
        [hucreler(rapor.sutunlar, kalin), *(hucreler(s, normal) for s in rapor.satirlar), hucreler(rapor.toplam, kalin)],
        colWidths=[g * birim for g in rapor.genislikler], repeatRows=1
    )
    tablo.setStyle(TableStyle([
        ('BACKGROUND', (0, 0), (-1, 0), colors.HexColor('#DDEBF7')),
        ('BACKGROUND', (0, -1), (-1, -1), colors.HexColor('#DDEBF7')),
        ('GRID', (0, 0), (-1, -1), 0.4, colors.HexColor('#BBBBBB')),
        ('VALIGN', (0, 0), (-1, -1), 'MIDDLE'),
    ]))

    def sayfa_no(kanvas, _):
        kanvas.setFont('Arial', 8)
        kanvas.drawRightString(belge.pagesize[0] - 12 * mm, 7 * mm, f'Sayfa {kanvas.getPageNumber()}')

    belge.build(
        [Paragraph(escape(rapor.baslik), baslik),
         Paragraph(f'Oluşturulma: {datetime.now():%d.%m.%Y %H:%M}', normal), Spacer(1, 5 * mm), tablo],
        onFirstPage=sayfa_no, onLaterPages=sayfa_no
    )
    return cikti.getvalue()

package com.veteriner.model;

import java.time.LocalDate;

public record StokGirisi(int urunId, int miktar, LocalDate sonKullanmaTarihi, String aciklama) {
}

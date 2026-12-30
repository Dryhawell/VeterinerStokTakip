package com.veteriner.model;

import java.time.LocalDateTime;

public record SatisIptali(LocalDateTime tarih, String neden, double iadeTutari) {
}

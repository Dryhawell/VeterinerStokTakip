package com.veteriner.model;

import java.time.LocalDateTime;

public class YedekDurumu {
    private LocalDateTime sonYedek;
    private String kopyaKlasoru;
    private boolean kopyalandi;

    public LocalDateTime getSonYedek() {
        return sonYedek;
    }

    public String getKopyaKlasoru() {
        return kopyaKlasoru;
    }

    public boolean isKopyalandi() {
        return kopyalandi;
    }
}

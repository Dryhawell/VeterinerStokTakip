package com.veteriner.util;

import java.util.Locale;

/** Para tutarlarının okunması ve yazılması. */
public final class Para {
    private Para() {
    }

    /**
     * "12,50", "12.50" ve "1.234,50" yazımlarını kabul eder. "1.234" gibi bin mi
     * 1,234 mü olduğu belirsiz yazımları NumberFormatException ile reddeder.
     */
    public static double oku(String metin) {
        String s = metin.trim();
        if (s.matches("\\d{1,3}(\\.\\d{3})+,\\d{1,2}")) {
            s = s.replace(".", "");
        }
        s = s.replace(',', '.');
        if (!s.matches("\\d+(\\.\\d{1,2})?")) {
            throw new NumberFormatException("Geçersiz tutar: " + metin);
        }
        return Double.parseDouble(s);
    }

    /** Düzenlenebilir alanlar için: 1234.5 -> "1234,50" */
    public static String yaz(double tutar) {
        return String.format(Locale.ROOT, "%.2f", tutar).replace('.', ',');
    }

    /** Kuruş altı kayan nokta artıklarını temizler. */
    public static double yuvarla(double tutar) {
        return Math.round(tutar * 100) / 100.0;
    }
}

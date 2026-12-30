package com.veteriner.util;

import javafx.scene.control.DatePicker;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.util.Callback;
import javafx.util.StringConverter;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;

/** Tarihlerin gg.aa.yyyy biçiminde okunması ve yazılması. */
public final class Tarih {
    private static final DateTimeFormatter YAZIM = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final DateTimeFormatter OKUMA =
        DateTimeFormatter.ofPattern("d.M.uuuu").withResolverStyle(ResolverStyle.STRICT);

    private Tarih() {
    }

    public static String yaz(LocalDate tarih) {
        return tarih == null ? "" : YAZIM.format(tarih);
    }

    public static DatePicker secici(LocalDate ilkDeger) {
        DatePicker secici = new DatePicker(ilkDeger);
        secici.setPromptText("gg.aa.yyyy");
        secici.setConverter(new StringConverter<>() {
            @Override
            public String toString(LocalDate tarih) {
                return yaz(tarih);
            }

            @Override
            public LocalDate fromString(String metin) {
                return metin == null || metin.isBlank() ? null : LocalDate.parse(metin.trim(), OKUMA);
            }
        });
        // Metin normalde ancak kutu ekrana çizilince dolar; oku() ondan önce de çalışmalı
        secici.getEditor().setText(yaz(ilkDeger));
        return secici;
    }

    /**
     * Kutuda yazan tarihi okur (Enter'a basılmamış olsa bile); boşsa null döner.
     * Geçersiz tarihte DateTimeException fırlatır.
     */
    public static LocalDate oku(DatePicker secici) throws DateTimeException {
        return secici.getConverter().fromString(secici.getEditor().getText());
    }

    /** Tarihi geçenleri kırmızı, 30 gün içinde dolacakları turuncu gösteren sütun. */
    public static <T> Callback<TableColumn<T, LocalDate>, TableCell<T, LocalDate>> sktHucresi() {
        return _ -> new TableCell<>() {
            @Override
            protected void updateItem(LocalDate tarih, boolean empty) {
                super.updateItem(tarih, empty);
                setText(empty ? null : tarih == null ? "-" : yaz(tarih));
                getStyleClass().removeAll("skt-gecti", "skt-uyari");
                if (!empty && tarih != null) {
                    if (tarih.isBefore(LocalDate.now())) {
                        getStyleClass().add("skt-gecti");
                    } else if (!tarih.isAfter(LocalDate.now().plusDays(30))) {
                        getStyleClass().add("skt-uyari");
                    }
                }
            }
        };
    }
}

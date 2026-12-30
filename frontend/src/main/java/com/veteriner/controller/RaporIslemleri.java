package com.veteriner.controller;

import com.veteriner.service.ApiService;
import com.veteriner.util.Tarih;
import javafx.application.HostServices;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.DateTimeException;
import java.time.LocalDate;

/** Raporun biçimini sorar, backend'den indirir, seçilen yere kaydeder ve açar. */
class RaporIslemleri {
    private final Window pencere;
    private final HostServices hostServices;

    RaporIslemleri(Window pencere, HostServices hostServices) {
        this.pencere = pencere;
        this.hostServices = hostServices;
    }

    private record Secim(String bicim, LocalDate baslangic, LocalDate bitis) {
    }

    void olustur(String tur, String baslik, boolean tarihAraligi) {
        secimDialogu(baslik, tarihAraligi).showAndWait().ifPresent(secim ->
            ApiService.getInstance().getRapor(tur, secim.bicim(), secim.baslangic(), secim.bitis())
                .thenAccept(icerik -> kaydet(icerik, baslik, secim.bicim()))
                .exceptionally(e -> {
                    hata(ApiService.hataMesaji(e));
                    return null;
                }));
    }

    private Dialog<Secim> secimDialogu(String baslik, boolean tarihAraligi) {
        Dialog<Secim> dialog = new Dialog<>();
        dialog.initOwner(pencere);
        dialog.setTitle(baslik);
        dialog.setHeaderText(baslik);
        ButtonType olusturButton = new ButtonType("Oluştur", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(olusturButton,
            new ButtonType("İptal", ButtonBar.ButtonData.CANCEL_CLOSE));

        ComboBox<String> bicimCombo = new ComboBox<>();
        bicimCombo.getItems().addAll("PDF", "Excel");
        bicimCombo.getSelectionModel().selectFirst();
        DatePicker baslangicPicker = Tarih.secici(LocalDate.now().withDayOfMonth(1));
        DatePicker bitisPicker = Tarih.secici(LocalDate.now());

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));
        grid.addRow(0, new Label("Biçim:"), bicimCombo);
        if (tarihAraligi) {
            grid.addRow(1, new Label("Başlangıç:"), baslangicPicker);
            grid.addRow(2, new Label("Bitiş:"), bitisPicker);
        }
        dialog.getDialogPane().setContent(grid);

        LocalDate[] aralik = new LocalDate[2];
        dialog.getDialogPane().lookupButton(olusturButton).addEventFilter(ActionEvent.ACTION, event -> {
            if (!tarihAraligi) {
                return;
            }
            try {
                aralik[0] = Tarih.oku(baslangicPicker);
                aralik[1] = Tarih.oku(bitisPicker);
            } catch (DateTimeException e) {
                aralik[0] = null;
            }
            if (aralik[0] == null || aralik[1] == null || aralik[0].isAfter(aralik[1])) {
                hata("Geçerli bir tarih aralığı girin (gg.aa.yyyy)");
                event.consume();
            }
        });
        dialog.setResultConverter(buton -> buton != olusturButton ? null
            : new Secim("PDF".equals(bicimCombo.getValue()) ? "pdf" : "xlsx", aralik[0], aralik[1]));
        return dialog;
    }

    private void kaydet(byte[] icerik, String baslik, String uzanti) {
        FileChooser secici = new FileChooser();
        secici.setTitle("Raporu Kaydet");
        secici.setInitialFileName(baslik + " " + LocalDate.now() + "." + uzanti);
        secici.getExtensionFilters().add(new FileChooser.ExtensionFilter(uzanti.toUpperCase(java.util.Locale.ROOT), "*." + uzanti));
        File dosya = secici.showSaveDialog(pencere);
        if (dosya == null) {
            return;
        }
        try {
            Files.write(dosya.toPath(), icerik);
        } catch (IOException e) {
            hata("Dosya kaydedilemedi. Aynı adlı rapor başka bir programda açık olabilir.");
            return;
        }
        hostServices.showDocument(dosya.toURI().toString());
    }

    private void hata(String mesaj) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.initOwner(pencere);
        alert.setTitle("Rapor");
        alert.setHeaderText("Rapor oluşturulamadı");
        alert.setContentText(mesaj);
        alert.showAndWait();
    }
}

package com.veteriner.controller;

import com.veteriner.model.Parti;
import com.veteriner.model.StokCikisi;
import com.veteriner.model.StokGirisi;
import com.veteriner.model.Urun;
import com.veteriner.service.ApiService;
import com.veteriner.util.Tarih;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.concurrent.CompletableFuture;

/** Bir ürünün partilerini gösterir; stok girişi ve satış dışı çıkış yapar. */
public class StokDialog extends Dialog<Void> {
    private final ApiService apiService = ApiService.getInstance();
    private final Urun urun;
    private final TableView<Parti> partiTable = new TableView<>();
    private final Label durum = new Label();
    private final Button girisButonu = new Button("Stok Ekle");
    private final Button cikisButonu = new Button("Stoktan Düş");

    public StokDialog(Urun urun, String stilDosyasi) {
        this.urun = urun;
        setTitle("Stok İşlemleri");
        setHeaderText(urun.getAd());
        getDialogPane().getButtonTypes().add(new ButtonType("Kapat", ButtonBar.ButtonData.CANCEL_CLOSE));
        getDialogPane().getStylesheets().add(stilDosyasi);

        TableColumn<Parti, LocalDate> sktColumn = new TableColumn<>("Son Kullanma Tarihi");
        sktColumn.setCellValueFactory(new PropertyValueFactory<>("sonKullanmaTarihi"));
        sktColumn.setCellFactory(Tarih.sktHucresi());
        sktColumn.setPrefWidth(200);
        TableColumn<Parti, Integer> miktarColumn = new TableColumn<>("Kalan Miktar");
        miktarColumn.setCellValueFactory(new PropertyValueFactory<>("kalanMiktar"));
        miktarColumn.setPrefWidth(150);
        partiTable.getColumns().add(sktColumn);
        partiTable.getColumns().add(miktarColumn);
        partiTable.setPlaceholder(new Label("Stokta ürün yok"));
        partiTable.setPrefSize(520, 180);

        VBox icerik = new VBox(12, partiTable, girisFormu(), cikisFormu(), durum);
        icerik.setPadding(new Insets(10));
        getDialogPane().setContent(icerik);
        partileriYukle();
    }

    private TitledPane girisFormu() {
        TextField miktarField = new TextField();
        DatePicker sktPicker = Tarih.secici(null);
        TextField aciklamaField = new TextField();
        aciklamaField.setPromptText("İsteğe bağlı, örn. fatura no");

        girisButonu.setOnAction(_ -> {
            Integer miktar = miktarOku(miktarField);
            if (miktar == null) {
                return;
            }
            LocalDate skt;
            try {
                skt = Tarih.oku(sktPicker);
            } catch (DateTimeException e) {
                durum.setText("Tarihi gg.aa.yyyy biçiminde girin, örn. 31.12.2027");
                return;
            }
            gonder(girisButonu,
                apiService.createStokGirisi(new StokGirisi(urun.getId(), miktar, skt, metin(aciklamaField))),
                miktar + " adet stoğa eklendi", () -> {
                    miktarField.clear();
                    sktPicker.setValue(null);
                    sktPicker.getEditor().clear();
                    aciklamaField.clear();
                });
        });

        GridPane grid = grid();
        grid.addRow(0, new Label("Miktar:"), miktarField, new Label("Son Kullanma:"), sktPicker);
        grid.add(new Label("Açıklama:"), 0, 1);
        grid.add(aciklamaField, 1, 1, 2, 1);
        grid.add(girisButonu, 3, 1);
        return panel("Stok Girişi", grid);
    }

    private TitledPane cikisFormu() {
        TextField miktarField = new TextField();
        TextField aciklamaField = new TextField();
        aciklamaField.setPromptText("örn. tarihi geçti, kırıldı, sayım farkı");

        cikisButonu.setOnAction(_ -> {
            Parti parti = partiTable.getSelectionModel().getSelectedItem();
            if (parti == null) {
                durum.setText("Önce yukarıdaki listeden düşülecek partiyi seçin");
                return;
            }
            Integer miktar = miktarOku(miktarField);
            if (miktar == null) {
                return;
            }
            gonder(cikisButonu,
                apiService.createStokCikisi(new StokCikisi(parti.getId(), miktar, metin(aciklamaField))),
                miktar + " adet stoktan düşüldü", () -> {
                    miktarField.clear();
                    aciklamaField.clear();
                });
        });

        GridPane grid = grid();
        grid.addRow(0, new Label("Miktar:"), miktarField, cikisButonu);
        grid.add(new Label("Açıklama:"), 0, 1);
        grid.add(aciklamaField, 1, 1, 2, 1);
        return panel("Stoktan Düşme (satış dışı, seçili partiden)", grid);
    }

    private void gonder(Button buton, CompletableFuture<Parti> istek, String basariMesaji, Runnable temizle) {
        buton.setDisable(true); // Çift tıklamada iki kez kaydedilmesin
        istek.thenAccept(_ -> {
            buton.setDisable(false);
            temizle.run();
            durum.setText(basariMesaji);
            partileriYukle();
        }).exceptionally(e -> {
            buton.setDisable(false);
            durum.setText(ApiService.hataMesaji(e));
            return null;
        });
    }

    private void partileriYukle() {
        apiService.getPartiler(urun.getId())
            .thenAccept(partiler -> partiTable.getItems().setAll(partiler))
            .exceptionally(e -> {
                durum.setText(ApiService.hataMesaji(e));
                return null;
            });
    }

    private Integer miktarOku(TextField alan) {
        try {
            int miktar = Integer.parseUnsignedInt(alan.getText().trim());
            if (miktar > 0) {
                return miktar;
            }
        } catch (NumberFormatException e) {
            // aşağıda bildirilir
        }
        durum.setText("Miktarı sıfırdan büyük bir tam sayı olarak girin");
        return null;
    }

    private static String metin(TextField alan) {
        return alan.getText() == null || alan.getText().isBlank() ? null : alan.getText().trim();
    }

    private static GridPane grid() {
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        return grid;
    }

    private static TitledPane panel(String baslik, GridPane grid) {
        TitledPane panel = new TitledPane(baslik, grid);
        panel.setCollapsible(false);
        return panel;
    }
}

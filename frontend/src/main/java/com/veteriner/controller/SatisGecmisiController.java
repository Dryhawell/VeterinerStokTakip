package com.veteriner.controller;

import com.veteriner.model.Satis;
import com.veteriner.model.SatisDetay;
import com.veteriner.model.SatisIptali;
import com.veteriner.service.ApiService;
import com.veteriner.util.Para;
import com.veteriner.util.Tarih;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.function.Function;

public class SatisGecmisiController {
    private static final DateTimeFormatter TARIH_SAAT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    private static final Locale TR = Locale.forLanguageTag("tr-TR");

    @FXML private TextField aramaField;
    @FXML private HBox tarihKutusu;
    @FXML private TableView<Satis> satisTable;
    @FXML private TableColumn<Satis, Integer> noColumn;
    @FXML private TableColumn<Satis, String> tarihColumn;
    @FXML private TableColumn<Satis, String> musteriColumn;
    @FXML private TableColumn<Satis, String> toplamColumn;
    @FXML private TableColumn<Satis, String> odenenColumn;
    @FXML private TableColumn<Satis, String> kalanColumn;
    @FXML private TableColumn<Satis, String> durumColumn;
    @FXML private TableView<SatisDetay> detayTable;
    @FXML private TableColumn<SatisDetay, String> urunColumn;
    @FXML private TableColumn<SatisDetay, Integer> miktarColumn;
    @FXML private TableColumn<SatisDetay, String> birimFiyatColumn;
    @FXML private TableColumn<SatisDetay, String> tutarColumn;
    @FXML private Label lblStatus;
    @FXML private Button iptalButton;

    private final ApiService apiService = ApiService.getInstance();
    private final ObservableList<Satis> satislar = FXCollections.observableArrayList();
    private final DatePicker baslangicPicker = Tarih.secici(LocalDate.now().minusDays(30));
    private final DatePicker bitisPicker = Tarih.secici(LocalDate.now());

    @FXML
    private void initialize() {
        baslangicPicker.setPrefWidth(130);
        bitisPicker.setPrefWidth(130);
        tarihKutusu.getChildren().addAll(baslangicPicker, new Label("-"), bitisPicker);

        noColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        metinSutunu(tarihColumn, s -> TARIH_SAAT.format(s.getTarih()));
        metinSutunu(musteriColumn, Satis::getMusteriAdi);
        metinSutunu(toplamColumn, s -> Para.yaz(s.getToplamTutar()));
        metinSutunu(odenenColumn, s -> Para.yaz(s.getOdenenTutar()));
        metinSutunu(kalanColumn, s -> Para.yaz(s.getKalanTutar()));
        metinSutunu(durumColumn, SatisGecmisiController::durum);
        metinSutunu(urunColumn, SatisDetay::getUrunAd);
        miktarColumn.setCellValueFactory(new PropertyValueFactory<>("miktar"));
        metinSutunu(birimFiyatColumn, d -> Para.yaz(d.getBirimFiyat()));
        metinSutunu(tutarColumn, d -> Para.yaz(d.getToplamFiyat()));

        satisTable.setRowFactory(_ -> new TableRow<>() {
            @Override
            protected void updateItem(Satis satis, boolean empty) {
                super.updateItem(satis, empty);
                getStyleClass().remove("iptal");
                if (!empty && satis != null && satis.getIptal() != null) {
                    getStyleClass().add("iptal");
                }
            }
        });

        FilteredList<Satis> filtreli = new FilteredList<>(satislar);
        aramaField.textProperty().addListener((_, _, metin) -> {
            String aranan = metin.toLowerCase(TR).trim();
            filtreli.setPredicate(s -> s.getMusteriAdi().toLowerCase(TR).contains(aranan));
        });
        satisTable.setItems(filtreli);
        satisTable.getSelectionModel().selectedItemProperty().addListener((_, _, satis) -> {
            if (satis == null) {
                detayTable.getItems().clear();
            } else {
                detayTable.getItems().setAll(satis.getSatisDetaylari());
            }
            iptalButton.setDisable(satis == null || satis.getIptal() != null);
        });
        listele();
    }

    @FXML
    private void handleListele() {
        lblStatus.setText("");
        listele();
    }

    private void listele() {
        LocalDate baslangic;
        LocalDate bitis;
        try {
            baslangic = Tarih.oku(baslangicPicker);
            bitis = Tarih.oku(bitisPicker);
        } catch (DateTimeException e) {
            lblStatus.setText("Tarihleri gg.aa.yyyy biçiminde girin");
            return;
        }
        if (baslangic == null || bitis == null || baslangic.isAfter(bitis)) {
            lblStatus.setText("Geçerli bir tarih aralığı girin");
            return;
        }
        apiService.getSatislar(baslangic, bitis)
            .thenAccept(satislar::setAll)
            .exceptionally(e -> {
                lblStatus.setText(ApiService.hataMesaji(e));
                return null;
            });
    }

    @FXML
    private void handleIptal() {
        Satis satis = satisTable.getSelectionModel().getSelectedItem();
        if (satis == null || satis.getIptal() != null) {
            return;
        }

        TextInputDialog onay = new TextInputDialog();
        onay.initOwner(satisTable.getScene().getWindow());
        onay.setTitle("Satış İptali");
        onay.setHeaderText(satis.getMusteriAdi() + " - " + Para.yaz(satis.getToplamTutar()) + " TL tutarındaki satış iptal edilsin mi?\n"
            + "Ürünler stoğa geri döner, veresiye kısmı borçtan düşülür. Bu işlem geri alınamaz.");
        onay.setContentText("Neden (isteğe bağlı):");
        ButtonType iptalEt = new ButtonType("Satışı İptal Et", ButtonBar.ButtonData.OK_DONE);
        onay.getDialogPane().getButtonTypes().setAll(iptalEt, new ButtonType("Vazgeç", ButtonBar.ButtonData.CANCEL_CLOSE));
        onay.setResultConverter(buton -> buton == iptalEt ? onay.getEditor().getText().trim() : null);

        onay.showAndWait().ifPresent(neden -> {
            iptalButton.setDisable(true);
            apiService.iptalSatis(satis.getId(), neden.isEmpty() ? null : neden)
                .thenAccept(sonuc -> {
                    double iade = sonuc.getIptal().iadeTutari();
                    lblStatus.setText(iade > 0
                        ? "Satış iptal edildi. Müşteriye iade edilecek tutar: " + Para.yaz(iade) + " TL"
                        : "Satış iptal edildi. Para iadesi gerekmiyor.");
                    listele();
                })
                .exceptionally(e -> {
                    lblStatus.setText(ApiService.hataMesaji(e));
                    listele();
                    return null;
                });
        });
    }

    private static String durum(Satis satis) {
        SatisIptali iptal = satis.getIptal();
        if (iptal == null) {
            return "Geçerli";
        }
        return "İptal " + TARIH_SAAT.format(iptal.tarih())
            + (iptal.iadeTutari() > 0 ? ", iade " + Para.yaz(iptal.iadeTutari()) + " TL" : "")
            + (iptal.neden() != null ? " (" + iptal.neden() + ")" : "");
    }

    private static <T> void metinSutunu(TableColumn<T, String> sutun, Function<T, String> deger) {
        sutun.setCellValueFactory(c -> new SimpleStringProperty(deger.apply(c.getValue())));
    }
}

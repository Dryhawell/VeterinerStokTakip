package com.veteriner.controller;

import com.veteriner.model.StokHareketi;
import com.veteriner.service.ApiService;
import com.veteriner.util.Tarih;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class StokHareketController {
    private static final DateTimeFormatter TARIH_SAAT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    private static final Locale TR = Locale.forLanguageTag("tr-TR");

    @FXML private TextField aramaField;
    @FXML private TableView<StokHareketi> hareketTable;
    @FXML private TableColumn<StokHareketi, String> tarihColumn;
    @FXML private TableColumn<StokHareketi, String> urunColumn;
    @FXML private TableColumn<StokHareketi, String> turColumn;
    @FXML private TableColumn<StokHareketi, String> miktarColumn;
    @FXML private TableColumn<StokHareketi, LocalDate> sktColumn;
    @FXML private TableColumn<StokHareketi, String> aciklamaColumn;
    @FXML private Label lblStatus;

    private final ObservableList<StokHareketi> hareketler = FXCollections.observableArrayList();

    @FXML
    private void initialize() {
        tarihColumn.setCellValueFactory(c -> new SimpleStringProperty(TARIH_SAAT.format(c.getValue().getTarih())));
        urunColumn.setCellValueFactory(new PropertyValueFactory<>("urunAd"));
        turColumn.setCellValueFactory(new PropertyValueFactory<>("tur"));
        miktarColumn.setCellValueFactory(c -> new SimpleStringProperty(String.format("%+d", c.getValue().getMiktar())));
        sktColumn.setCellValueFactory(new PropertyValueFactory<>("sonKullanmaTarihi"));
        sktColumn.setCellFactory(Tarih.sktHucresi());
        aciklamaColumn.setCellValueFactory(new PropertyValueFactory<>("aciklama"));

        FilteredList<StokHareketi> filtreli = new FilteredList<>(hareketler);
        aramaField.textProperty().addListener((_, _, metin) -> {
            String aranan = metin.toLowerCase(TR).trim();
            filtreli.setPredicate(h -> h.getUrunAd().toLowerCase(TR).contains(aranan));
        });
        hareketTable.setItems(filtreli);

        ApiService.getInstance().getStokHareketleri()
            .thenAccept(hareketler::setAll)
            .exceptionally(e -> {
                lblStatus.setText(ApiService.hataMesaji(e));
                return null;
            });
    }
}

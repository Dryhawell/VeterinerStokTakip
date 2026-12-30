package com.veteriner.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import com.veteriner.MainApp;

/**
 * Ana pencere için controller sınıfı bulunuyor.
 * Menü çubuğunu ve ana layout'u yönetir.
 */
public class RootLayoutController {
    private MainApp mainApp;

    public void setMainApp(MainApp mainApp) {
        this.mainApp = mainApp;
    }

    @FXML
    private void initialize() {
        // İnitialize işlemleri var
    }

    @FXML
    private void handleShowDashboard() {
        mainApp.showDashboardView();
    }

    @FXML
    private void handleShowKategoriler() {
        mainApp.showKategoriView();
    }

    @FXML
    private void handleShowUrunler() {
        mainApp.showUrunView();
    }

    @FXML
    private void handleShowMusteriler() {
        mainApp.showMusteriView();
    }

    @FXML
    private void handleYeniSatis() {
        mainApp.showSatisView();
    }

    /**
     * Satış geçmişi ekranını açar
     */
    @FXML
    private void handleShowSatislar() {
        mainApp.showSatisGecmisiView();
    }

    @FXML
    private void handleShowStokHareketleri() {
        mainApp.showStokHareketleriView();
    }

    @FXML
    private void handleStokRaporu() {
        raporlar().olustur("stok", "Stok Raporu", false);
    }

    @FXML
    private void handleSatisRaporu() {
        raporlar().olustur("satis", "Satış Raporu", true);
    }

    @FXML
    private void handleBorcRaporu() {
        raporlar().olustur("borc", "Müşteri Borç Raporu", false);
    }

    private RaporIslemleri raporlar() {
        return new RaporIslemleri(mainApp.getPrimaryStage(), mainApp.getHostServices());
    }

    /**
     * Hakkında diyalogunu gösterir
     */
    @FXML
    private void handleAbout() {
        Alert alert = new Alert(AlertType.INFORMATION);
        alert.setTitle("Veteriner Stok Takip");
        alert.setHeaderText("Hakkında");
        alert.setContentText("Veteriner Klinikleri için Stok ve Veresiye Takip Sistemi\nSürüm 1.0");
        alert.showAndWait();
    }

    /**
     * Uygulamayı kapatır
     */
    @FXML
    private void handleExit() {
        System.exit(0);
    }
}
package com.veteriner.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import com.veteriner.MainApp;
import com.veteriner.model.KategoriOzet;
import com.veteriner.model.UyariResponse.SktUyarisi;
import com.veteriner.model.YedekDurumu;
import com.veteriner.service.ApiService;
import javafx.application.Platform;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class DashboardController {
    @FXML
    private Label yedekLabel;

    @FXML
    private Label gunlukSatisLabel;
    
    @FXML
    private Label aylikSatisLabel;
    
    @FXML
    private Label toplamBorcLabel;
    
    @FXML
    private Label toplamSatisLabel;

    @FXML
    private Label toplamTahsilatLabel;

    @FXML
    private TableView<KategoriOzet> kategoriTable;

    @FXML
    private TableColumn<KategoriOzet, String> kategoriAdColumn;

    @FXML
    private TableColumn<KategoriOzet, Integer> urunSayisiColumn;

    @FXML
    private TableColumn<KategoriOzet, Double> stokDegeriColumn;

    @FXML
    private ListView<String> kritikStokListView;
    
    @FXML
    private ListView<SktUyarisi> sktListView;
    
    @FXML
    private ListView<String> borcluMusterilerListView;
    
    @FXML
    private BarChart<String, Number> satislarChart;

    private final NumberFormat currencyFormatter = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("tr-TR"));

    @FXML
    private void initialize() {
        kategoriAdColumn.setCellValueFactory(new PropertyValueFactory<>("ad"));
        urunSayisiColumn.setCellValueFactory(new PropertyValueFactory<>("urunSayisi"));
        stokDegeriColumn.setCellValueFactory(new PropertyValueFactory<>("stokDegeri"));
        stokDegeriColumn.setCellFactory(_ -> new TableCell<>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : currencyFormatter.format(item));
            }
        });

        kritikStokListView.setPlaceholder(new Label("Kritik seviyede ürün yok"));
        borcluMusterilerListView.setPlaceholder(new Label("Borçlu müşteri yok"));
        sktListView.setPlaceholder(new Label("Tarihi yaklaşan ürün yok"));
        sktListView.setCellFactory(_ -> new ListCell<>() {
            @Override
            protected void updateItem(SktUyarisi uyari, boolean empty) {
                super.updateItem(uyari, empty);
                getStyleClass().removeAll("skt-gecti", "skt-uyari");
                if (empty || uyari == null) {
                    setText(null);
                    return;
                }
                int gun = uyari.getKalanGun();
                String durum = gun < 0 ? -gun + " gün önce geçti" : gun == 0 ? "bugün son gün" : gun + " gün kaldı";
                setText(uyari.getUrunAd() + " (" + uyari.getKalanMiktar() + " adet) - " + durum);
                getStyleClass().add(gun < 0 ? "skt-gecti" : "skt-uyari");
            }
        });

        // İlk yükleme
        refreshDashboard();
    }

    public void setMainApp(MainApp mainApp) {
        // MainApp referansı şu an için kullanılmıyor
    }

    private void yedekDurumunuGoster(YedekDurumu durum) {
        String metin = durum.getSonYedek() == null ? "Henüz yedek alınmadı"
            : "Son yedek: " + durum.getSonYedek().format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"));
        if (durum.getKopyaKlasoru() == null) {
            metin += "  •  Google Drive bulunamadı, yedekler yalnızca bu bilgisayarda";
        } else if (durum.isKopyalandi()) {
            metin += "  •  İkinci kopya: " + durum.getKopyaKlasoru();
        } else {
            metin += "  •  İkinci kopya alınamadı: " + durum.getKopyaKlasoru();
        }
        yedekLabel.setText(metin);
        yedekLabel.setStyle(durum.isKopyalandi() ? "-fx-text-fill: #2e7d32;" : "-fx-text-fill: #c62828;");
    }

    private void refreshDashboard() {
        ApiService.getInstance().getYedekDurumu()
            .thenAccept(this::yedekDurumunuGoster)
            .exceptionally(_ -> {
                yedekLabel.setText("Yedek durumu alınamadı");
                return null;
            });
        // Label'ları sıfırla
        if (gunlukSatisLabel != null) gunlukSatisLabel.setText("0 TL");
        if (aylikSatisLabel != null) aylikSatisLabel.setText("0 TL");
        if (toplamBorcLabel != null) toplamBorcLabel.setText("0 TL");
        
        // ListView'ları temizle
        if (kritikStokListView != null) kritikStokListView.getItems().clear();
        if (borcluMusterilerListView != null) borcluMusterilerListView.getItems().clear();
        
        // Grafikleri temizle
        if (satislarChart != null) satislarChart.getData().clear();
        ApiService.getInstance().getUyarilar()
            .thenAccept(uyarilar -> sktListView.getItems().setAll(uyarilar.getSkt()))
            .exceptionally(e -> {
                sktListView.setPlaceholder(new Label("Uyarılar alınamadı"));
                return null;
            });
        ApiService.getInstance().getDashboard()
            .thenAccept(dashboard -> Platform.runLater(() -> {
                try {
                    // Üst bilgi kartlarını güncelle
                    gunlukSatisLabel.setText(currencyFormatter.format(dashboard.getGunlukSatis()));
                    aylikSatisLabel.setText(currencyFormatter.format(dashboard.getAylikSatis()));
                    toplamBorcLabel.setText(currencyFormatter.format(dashboard.getToplamBorc()));
                    
                    toplamSatisLabel.setText(currencyFormatter.format(dashboard.getToplamSatis()));
                    toplamTahsilatLabel.setText(currencyFormatter.format(dashboard.getToplamTahsilat()));
                    kategoriTable.getItems().setAll(dashboard.getKategoriOzetleri());

                    // Borçlu müşteriler listesini güncelle
                    borcluMusterilerListView.getItems().clear();
                    dashboard.getBorcluMusteriler().forEach(musteri ->
                        borcluMusterilerListView.getItems().add(
                            musteri.getAdSoyad() + " - " + currencyFormatter.format(musteri.getBorc())));

                    // Kritik stok listesini güncelle
                    kritikStokListView.getItems().clear();
                    dashboard.getKritikUrunler().forEach(urun -> {
                        kritikStokListView.getItems().add(String.format("%s (Stok: %d, Kritik: %d)",
                            urun.getAd(), urun.getStok(), urun.getKritikStok()));
                    });
                    
                    // Son satışlar grafiğini güncelle
                    satislarChart.getData().clear();
                    XYChart.Series<String, Number> series = new XYChart.Series<>();
                    series.setName("Satış Tutarı");
                    dashboard.getSonSatislar().forEach(satis -> {
                        series.getData().add(new XYChart.Data<>(
                            satis.getTarih().toString().split("T")[0], // ISO tarih formatından sadece tarih kısmını al
                            satis.getToplamTutar()
                        ));
                    });
                    satislarChart.getData().add(series);
                    
                    // En çok satılan ürünler grafiğini güncelle
                    XYChart.Series<String, Number> urunSeries = new XYChart.Series<>();
                    urunSeries.setName("Satış Adedi");
                    dashboard.getEnCokSatilanUrunler().forEach(urun -> {
                        urunSeries.getData().add(new XYChart.Data<>(
                            urun.getAd(),
                            urun.getToplamSatis()
                        ));
                    });
                    satislarChart.getData().add(urunSeries);
                } catch (Exception e) {
                    e.printStackTrace();
                    Alert alert = new Alert(Alert.AlertType.ERROR);
                    alert.setTitle("Dashboard Hatası");
                    alert.setHeaderText("Dashboard verisi alınamadı");
                    alert.setContentText(ApiService.hataMesaji(e));
                    alert.showAndWait();
                }
            }))
            .exceptionally(e -> {
                Platform.runLater(() -> {
                    e.printStackTrace();
                    Alert alert = new Alert(Alert.AlertType.ERROR);
                    alert.setTitle("Dashboard Hatası");
                    alert.setHeaderText("Dashboard verisi alınamadı");
                    alert.setContentText(ApiService.hataMesaji(e));
                    alert.showAndWait();
                });
                return null;
            });
    }
}
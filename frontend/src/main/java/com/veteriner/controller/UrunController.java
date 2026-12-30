package com.veteriner.controller;

import com.veteriner.model.Urun;
import com.veteriner.model.Kategori;
import com.veteriner.service.ApiService;
import com.veteriner.util.Para;
import com.veteriner.util.Tarih;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.scene.layout.GridPane;
import javafx.util.StringConverter;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.Optional;

public class UrunController {
    @FXML
    private TextField aramaField;
    
    @FXML
    private TableView<Urun> urunTable;
    
    @FXML
    private TableColumn<Urun, Integer> idColumn;
    
    @FXML
    private TableColumn<Urun, String> adColumn;
    
    @FXML
    private TableColumn<Urun, String> kategoriColumn;
    
    @FXML
    private TableColumn<Urun, Integer> stokMiktariColumn;
    
    @FXML
    private TableColumn<Urun, Integer> kritikStokColumn;
    
    @FXML
    private TableColumn<Urun, Double> satisFiyatiColumn;
    
    @FXML
    private TableColumn<Urun, LocalDate> enYakinSktColumn;
    
    @FXML
    private TableColumn<Urun, Void> islemlerColumn;
    
    private ObservableList<Urun> urunler = FXCollections.observableArrayList();
    private FilteredList<Urun> filteredUrunler;
    private ApiService apiService;
    private ObservableList<Kategori> kategoriler = FXCollections.observableArrayList();
    
    @FXML
    private void initialize() {
        apiService = ApiService.getInstance();
        setupTable();
        setupSearch();
        loadData();
    }
    
    private void setupTable() {
        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        adColumn.setCellValueFactory(new PropertyValueFactory<>("ad"));
        kategoriColumn.setCellValueFactory(cellData -> {
            Integer kategoriId = cellData.getValue().getKategoriId();
            Kategori kategori = kategoriler.stream()
                .filter(k -> k.getId().equals(kategoriId))
                .findFirst()
                .orElse(null);
            return new javafx.beans.property.SimpleStringProperty(
                kategori != null ? kategori.getAd() : "");
        });
        stokMiktariColumn.setCellValueFactory(new PropertyValueFactory<>("stokMiktari"));
        kritikStokColumn.setCellValueFactory(new PropertyValueFactory<>("kritikStok"));
        satisFiyatiColumn.setCellValueFactory(new PropertyValueFactory<>("satisFiyati"));
        
        enYakinSktColumn.setCellValueFactory(new PropertyValueFactory<>("enYakinSkt"));
        enYakinSktColumn.setCellFactory(Tarih.sktHucresi());
        
        // İşlemler için butonlar
        islemlerColumn.setCellFactory(_ -> new TableCell<>() {
            private final Button stokBtn = new Button("Stok");
            private final Button duzenleBtn = new Button("Düzenle");
            private final Button silBtn = new Button("Sil");
            private final HBox buttons = new HBox(5, stokBtn, duzenleBtn, silBtn);
            
            {
                duzenleBtn.getStyleClass().add("edit-button");
                silBtn.getStyleClass().add("delete-button");
                
                stokBtn.setOnAction(_ -> {
                    Urun urun = getTableView().getItems().get(getIndex());
                    new StokDialog(urun, getClass().getResource("/styles/styles.css").toExternalForm()).showAndWait();
                    loadUrunler();
                });
                
                duzenleBtn.setOnAction(_ -> {
                    Urun urun = getTableView().getItems().get(getIndex());
                    handleUrunDuzenle(urun);
                });
                
                silBtn.setOnAction(_ -> {
                    Urun urun = getTableView().getItems().get(getIndex());
                    handleUrunSil(urun);
                });
            }
            
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    setGraphic(buttons);
                }
            }
        });
        
        // Birim fiyat formatını ekliyoruz
        satisFiyatiColumn.setCellFactory(_ -> new TableCell<>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(String.format("%.2f ₺", item));
                }
            }
        });
        
        filteredUrunler = new FilteredList<>(urunler, _ -> true);
        urunTable.setItems(filteredUrunler);
    }
    
    private void setupSearch() {
        aramaField.textProperty().addListener((_, __, newValue) -> {
            filteredUrunler.setPredicate(urun -> {
                if (newValue == null || newValue.isEmpty()) {
                    return true;
                }
                
                String lowerCaseFilter = newValue.toLowerCase();
                
                if (urun.getAd().toLowerCase().contains(lowerCaseFilter)) {
                    return true;
                }
                
                Kategori kategori = kategoriler.stream()
                    .filter(k -> k.getId().equals(urun.getKategoriId()))
                    .findFirst()
                    .orElse(null);
                
                if (kategori != null && kategori.getAd().toLowerCase().contains(lowerCaseFilter)) {
                    return true;
                }
                
                return false;
            });
        });
    }
    
    private void loadData() {
        // Kategorileri yükle
        apiService.getKategoriler().thenAccept(response -> {
            javafx.application.Platform.runLater(() -> {
                kategoriler.setAll(response);
                // Kategoriler yüklendikten sonra ürünleri yükle
                loadUrunler();
            });
        }).exceptionally(e -> {
            javafx.application.Platform.runLater(() -> {
                showError("Kategoriler yüklenirken bir hata oluştu", ApiService.hataMesaji(e));
            });
            return null;
        });
    }
    
    private void loadUrunler() {
        apiService.getUrunler().thenAccept(response -> {
            javafx.application.Platform.runLater(() -> {
                urunler.setAll(response);
            });
        }).exceptionally(e -> {
            javafx.application.Platform.runLater(() -> {
                showError("Ürünler yüklenirken bir hata oluştu", ApiService.hataMesaji(e));
            });
            return null;
        });
    }
    
    @FXML
    private void handleYeniUrun() {
        Dialog<Urun> dialog = createUrunDialog(null);
        Optional<Urun> result = dialog.showAndWait();
        
        result.ifPresent(yeniUrun -> {
            apiService.createUrun(yeniUrun).thenAccept(response -> {
                javafx.application.Platform.runLater(() -> {
                    urunler.add(response);
                    showInfo("Başarılı", "Ürün başarıyla eklendi");
                });
            }).exceptionally(e -> {
                javafx.application.Platform.runLater(() -> {
                    showError("Ürün eklenirken bir hata oluştu", ApiService.hataMesaji(e));
                });
                return null;
            });
        });
    }
    
    private void handleUrunDuzenle(Urun urun) {
        Dialog<Urun> dialog = createUrunDialog(urun);
        Optional<Urun> result = dialog.showAndWait();
        
        result.ifPresent(guncelUrun -> {
            guncelUrun.setId(urun.getId());
            
            apiService.updateUrun(urun.getId(), guncelUrun).thenAccept(response -> {
                javafx.application.Platform.runLater(() -> {
                    int index = urunler.indexOf(urun);
                    urunler.set(index, response);
                    showInfo("Başarılı", "Ürün başarıyla güncellendi");
                });
            }).exceptionally(e -> {
                javafx.application.Platform.runLater(() -> {
                    showError("Ürün güncellenirken bir hata oluştu", ApiService.hataMesaji(e));
                });
                return null;
            });
        });
    }
    
    private void handleUrunSil(Urun urun) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Ürün Sil");
        alert.setHeaderText("Ürün Silme Onayı");
        alert.setContentText("'" + urun.getAd() + "' ürününü silmek istediğinize emin misiniz?");
        
        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            apiService.deleteUrun(urun.getId()).thenAccept(_ -> {
                javafx.application.Platform.runLater(() -> {
                    urunler.remove(urun);
                    showInfo("Başarılı", "Ürün başarıyla silindi");
                });
            }).exceptionally(e -> {
                javafx.application.Platform.runLater(() -> {
                    showError("Ürün silinirken bir hata oluştu", ApiService.hataMesaji(e));
                });
                return null;
            });
        }
    }
    
    private Dialog<Urun> createUrunDialog(Urun urun) {
        Dialog<Urun> dialog = new Dialog<>();
        dialog.setTitle(urun == null ? "Yeni Ürün" : "Ürün Düzenle");
        dialog.setHeaderText(urun == null ? "Yeni ürün ekle" : "Ürün bilgilerini düzenle");

        ButtonType kaydetButton = new ButtonType("Kaydet", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(kaydetButton,
            new ButtonType("İptal", ButtonBar.ButtonData.CANCEL_CLOSE));

        TextField adField = new TextField();
        ComboBox<Kategori> kategoriCombo = new ComboBox<>(kategoriler);
        kategoriCombo.setPromptText("Kategori seçin");
        kategoriCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Kategori kategori) {
                return kategori != null ? kategori.getAd() : "";
            }

            @Override
            public Kategori fromString(String string) {
                return null;
            }
        });
        TextField markaField = new TextField();
        TextField birimField = new TextField();
        birimField.setPromptText("adet, kutu, tablet...");
        TextField alisFiyatiField = new TextField();
        alisFiyatiField.setPromptText("0,00");
        TextField satisFiyatiField = new TextField();
        satisFiyatiField.setPromptText("0,00");
        TextField stokMiktariField = new TextField();
        DatePicker sktPicker = Tarih.secici(null);
        TextField kritikStokField = new TextField();
        TextField aciklamaField = new TextField();

        if (urun != null) {
            adField.setText(urun.getAd());
            kategoriler.stream()
                .filter(k -> k.getId().equals(urun.getKategoriId()))
                .findFirst()
                .ifPresent(kategoriCombo::setValue);
            markaField.setText(urun.getMarka());
            birimField.setText(urun.getBirim());
            alisFiyatiField.setText(Para.yaz(urun.getAlisFiyati()));
            satisFiyatiField.setText(Para.yaz(urun.getSatisFiyati()));
            kritikStokField.setText(urun.getKritikStok().toString());
            aciklamaField.setText(urun.getAciklama());
        }

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 20, 10, 10));
        grid.addRow(0, new Label("Ürün Adı:"), adField);
        grid.addRow(1, new Label("Kategori:"), kategoriCombo);
        grid.addRow(2, new Label("Marka:"), markaField);
        grid.addRow(3, new Label("Birim:"), birimField);
        grid.addRow(4, new Label("Alış Fiyatı:"), alisFiyatiField);
        grid.addRow(5, new Label("Satış Fiyatı:"), satisFiyatiField);
        grid.addRow(6, new Label("Kritik Stok:"), kritikStokField);
        grid.addRow(7, new Label("Açıklama:"), aciklamaField);
        if (urun == null) {
            grid.addRow(8, new Label("Eldeki Stok:"), stokMiktariField);
            grid.addRow(9, new Label("Son Kullanma:"), sktPicker);
        } else {
            grid.add(new Label("Stok, listedeki \"Stok\" butonundan değiştirilir."), 0, 8, 2, 1);
        }
        dialog.getDialogPane().setContent(grid);

        // Hatalı girişte pencere kapanmaz, girilen bilgiler korunur
        Urun yeniUrun = new Urun();
        dialog.getDialogPane().lookupButton(kaydetButton).addEventFilter(ActionEvent.ACTION, event -> {
            if (adField.getText() == null || adField.getText().isBlank()) {
                showError("Eksik bilgi", "Lütfen ürün adını girin");
                event.consume();
                return;
            }
            if (kategoriCombo.getValue() == null) {
                showError("Eksik bilgi", "Lütfen bir kategori seçin");
                event.consume();
                return;
            }
            try {
                yeniUrun.setAlisFiyati(Para.oku(alisFiyatiField.getText()));
                yeniUrun.setSatisFiyati(Para.oku(satisFiyatiField.getText()));
                if (urun == null) {
                    yeniUrun.setStokMiktari(Integer.parseUnsignedInt(stokMiktariField.getText().trim()));
                    yeniUrun.setSonKullanmaTarihi(Tarih.oku(sktPicker));
                }
                yeniUrun.setKritikStok(Integer.parseUnsignedInt(kritikStokField.getText().trim()));
            } catch (NumberFormatException e) {
                showError("Hatalı sayı", "Fiyatları 12,50 biçiminde, stok miktarlarını tam sayı olarak girin");
                event.consume();
                return;
            } catch (DateTimeException e) {
                showError("Hatalı tarih", "Son kullanma tarihini gg.aa.yyyy biçiminde girin, örn. 31.12.2027");
                event.consume();
                return;
            }
            yeniUrun.setAd(adField.getText().trim());
            yeniUrun.setKategoriId(kategoriCombo.getValue().getId());
            yeniUrun.setMarka(bosIseNull(markaField.getText()));
            yeniUrun.setBirim(bosIseNull(birimField.getText()));
            yeniUrun.setAciklama(bosIseNull(aciklamaField.getText()));
        });

        dialog.setResultConverter(button -> button == kaydetButton ? yeniUrun : null);
        return dialog;
    }

    private static String bosIseNull(String metin) {
        return metin == null || metin.isBlank() ? null : metin.trim();
    }
    
    private void showError(String header, String content) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Hata");
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.showAndWait();
    }
    
    private void showInfo(String header, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Bilgi");
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.showAndWait();
    }
}

package com.veteriner;

import com.veteriner.controller.RootLayoutController;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;

public class MainApp extends Application {

    private Stage primaryStage;
    private BorderPane rootLayout;

    @Override
    public void start(Stage primaryStage) {
        this.primaryStage = primaryStage;
        this.primaryStage.setTitle("Veteriner Stok Takip Programı");
        initRootLayout();
        showDashboardView();
    }

    private void initRootLayout() {
        try {
            FXMLLoader loader = new FXMLLoader();
            loader.setLocation(getClass().getResource("/fxml/RootLayout.fxml"));
            rootLayout = (BorderPane) loader.load();

            Scene scene = new Scene(rootLayout);
            primaryStage.setScene(scene);

            RootLayoutController controller = loader.getController();
            controller.setMainApp(this);

            primaryStage.show();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void showDashboardView() {
        ekranGoster("/fxml/DashboardView.fxml");
    }

    public void showKategoriView() {
        ekranGoster("/fxml/Kategoriler.fxml");
    }

    public void showUrunView() {
        ekranGoster("/fxml/UrunListesi.fxml");
    }

    public void showStokHareketleriView() {
        ekranGoster("/fxml/StokHareketleri.fxml");
    }

    public void showMusteriView() {
        ekranGoster("/fxml/MusteriView.fxml");
    }

    public void showSatisView() {
        ekranGoster("/fxml/SatisView.fxml");
    }

    public void showSatisGecmisiView() {
        ekranGoster("/fxml/SatisGecmisi.fxml");
    }

    private void ekranGoster(String fxml) {
        try {
            Parent ekran = FXMLLoader.load(MainApp.class.getResource(fxml));
            rootLayout.setCenter(ekran);
        } catch (Exception e) {
            e.printStackTrace();
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Hata");
            alert.setHeaderText("Ekran açılamadı");
            alert.setContentText(fxml);
            alert.showAndWait();
        }
    }

    public Stage getPrimaryStage() {
        return primaryStage;
    }

    public static void main(String[] args) {
        launch(args);
    }
}

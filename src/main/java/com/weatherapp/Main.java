package com.weatherapp;

import com.weatherapp.config.AppConfig;
import com.weatherapp.service.DatabaseService;
import com.weatherapp.service.WeatherApiService;
import com.weatherapp.ui.WeatherController;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.stage.Stage;

public class Main extends Application {

    @Override
    public void start(Stage primaryStage) {
        AppConfig config = new AppConfig();
        String apiKey = config.getProperty("weather.api.key");
        String dbUrl = config.getProperty("db.url");

        if (apiKey == null || apiKey.isEmpty()) {
            showError("API ключ не найден в application.properties");
            return;
        }

        WeatherApiService apiService = new WeatherApiService(apiKey);
        DatabaseService dbService = new DatabaseService(dbUrl);

        WeatherController controller = new WeatherController();

        VBox mainLayout = buildUI(controller);
        controller.initialize(apiService, dbService);

        Scene scene = new Scene(mainLayout, 900, 650);
        primaryStage.setTitle("Погодное приложение");
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    private VBox buildUI(WeatherController controller) {
        // Верхняя панель: поиск
        HBox searchBox = new HBox(10);
        searchBox.setAlignment(Pos.CENTER_LEFT);
        searchBox.setPadding(new Insets(15));
        searchBox.setStyle("-fx-background-color: #eaf3fb;");

        ComboBox<String> cityInput = new ComboBox<>();
        cityInput.setEditable(true);
        cityInput.setPromptText("Введите название города...");
        cityInput.setPrefWidth(320);
        cityInput.setPrefHeight(32);
        controller.setCityInput(cityInput);

        Button searchBtn = new Button("🔍 Найти");
        searchBtn.setOnAction(e -> controller.onSearchClicked());
        controller.setSearchBtn(searchBtn);

        Button addToFavBtn = new Button("⭐ В избранное");
        addToFavBtn.setOnAction(e -> controller.onAddToFavClicked());
        controller.setAddToFavBtn(addToFavBtn);

        Button removeFromFavBtn = new Button("🗑 Удалить");
        removeFromFavBtn.setOnAction(e -> controller.onRemoveFromFavClicked());
        controller.setRemoveFromFavBtn(removeFromFavBtn);

        searchBox.getChildren().addAll(cityInput, searchBtn, addToFavBtn, removeFromFavBtn);

        // Левая панель: избранное
        ListView<String> favoritesList = new ListView<>();
        favoritesList.setPrefWidth(200);
        favoritesList.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) controller.onFavoriteSelected();
        });
        controller.setFavoritesList(favoritesList);

        Label favLabel = new Label("📌 Избранные города:");
        favLabel.setStyle("-fx-font-weight: bold; -fx-padding: 5px;");
        VBox leftPanel = new VBox(5, favLabel, favoritesList);
        leftPanel.setPadding(new Insets(10));

        // Центральная панель: текущая погода
        VBox currentWeatherBox = new VBox(10);
        currentWeatherBox.setAlignment(Pos.CENTER);
        currentWeatherBox.setPadding(new Insets(20));
        currentWeatherBox.setStyle("-fx-background-color: white; -fx-background-radius: 12; " +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 10, 0, 0, 2);");

        Label cityNameLabel = new Label("—");
        cityNameLabel.setStyle("-fx-font-size: 32px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        controller.setCityNameLabel(cityNameLabel);

        ImageView weatherIcon = new ImageView();
        weatherIcon.setFitHeight(110);
        weatherIcon.setFitWidth(110);
        controller.setWeatherIcon(weatherIcon);

        Label tempLabel = new Label("—");
        tempLabel.setStyle("-fx-font-size: 24px; -fx-font-weight: bold;");
        controller.setTempLabel(tempLabel);

        Label descLabel = new Label("—");
        descLabel.setStyle("-fx-font-size: 18px; -fx-text-fill: #7f8c8d;");
        controller.setDescLabel(descLabel);

        Label detailsLabel = new Label("Введите город для отображения погоды");
        detailsLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #34495e; -fx-padding: 10px;");
        detailsLabel.setWrapText(true);
        detailsLabel.setMaxWidth(400);
        controller.setDetailsLabel(detailsLabel);

        currentWeatherBox.getChildren().addAll(cityNameLabel, weatherIcon, tempLabel, descLabel, detailsLabel);

        // Нижняя панель: прогноз
        VBox forecastBox = new VBox(8);
        forecastBox.setPadding(new Insets(10));
        controller.setForecastBox(forecastBox);

        Label forecastTitle = new Label("📅 Прогноз на 4 дня:");
        forecastTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 16px; -fx-padding: 10px 0 0 10px;");

        VBox rightPanel = new VBox(10, currentWeatherBox, forecastTitle, forecastBox);
        rightPanel.setPadding(new Insets(10));
        VBox.setVgrow(forecastBox, Priority.ALWAYS);

        HBox contentBox = new HBox(10, leftPanel, rightPanel);
        HBox.setHgrow(rightPanel, Priority.ALWAYS);

        VBox mainLayout = new VBox(10, searchBox, contentBox);
        mainLayout.setPadding(new Insets(5));
        mainLayout.setStyle("-fx-background-color: #f0f4f8;");

        return mainLayout;
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Ошибка");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    public static void main(String[] args) {
        launch(args);
    }
}


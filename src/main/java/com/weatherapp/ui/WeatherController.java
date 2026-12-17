package com.weatherapp.ui;

import com.weatherapp.model.CurrentWeather;
import com.weatherapp.model.ForecastDay;
import com.weatherapp.service.DatabaseService;
import com.weatherapp.service.WeatherApiService;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Optional;

public class WeatherController {
    private static final Logger logger = LoggerFactory.getLogger(WeatherController.class);

    private ComboBox<String> cityInput;
    private Button searchBtn;
    private Button addToFavBtn;
    private Button removeFromFavBtn;
    private ListView<String> favoritesList;

    private Label cityNameLabel;
    private Label tempLabel;
    private Label descLabel;
    private Label detailsLabel;
    private ImageView weatherIcon;
    private VBox forecastBox;

    private WeatherApiService apiService;
    private DatabaseService dbService;
    private double currentLat;
    private double currentLon;

    public void setCityInput(ComboBox<String> cityInput) { this.cityInput = cityInput; }
    public void setSearchBtn(Button searchBtn) { this.searchBtn = searchBtn; }
    public void setAddToFavBtn(Button addToFavBtn) { this.addToFavBtn = addToFavBtn; }
    public void setRemoveFromFavBtn(Button removeFromFavBtn) { this.removeFromFavBtn = removeFromFavBtn; }
    public void setFavoritesList(ListView<String> favoritesList) { this.favoritesList = favoritesList; }
    public void setCityNameLabel(Label cityNameLabel) { this.cityNameLabel = cityNameLabel; }
    public void setTempLabel(Label tempLabel) { this.tempLabel = tempLabel; }
    public void setDescLabel(Label descLabel) { this.descLabel = descLabel; }
    public void setDetailsLabel(Label detailsLabel) { this.detailsLabel = detailsLabel; }
    public void setWeatherIcon(ImageView weatherIcon) { this.weatherIcon = weatherIcon; }
    public void setForecastBox(VBox forecastBox) { this.forecastBox = forecastBox; }

    public void initialize(WeatherApiService apiService, DatabaseService dbService) {
        this.apiService = apiService;
        this.dbService = dbService;
        logger.info("Контроллер инициализирован");
        refreshFavoritesList();
        setupAutocomplete();
        loadLastCity();
    }

    private void setupAutocomplete() {
        cityInput.getEditor().textProperty().addListener((obs, oldText, newText) -> {
            if (!cityInput.isFocused()) return;
            if (newText.length() >= 3) {
                new Thread(() -> {
                    try {
                        Thread.sleep(400); // debounce
                        List<String> suggestions = apiService.searchCitySuggestions(newText);
                        Platform.runLater(() -> {
                            if (cityInput.getEditor().getText().equals(newText)) {
                                cityInput.getItems().setAll(suggestions);
                                if (!suggestions.isEmpty()) cityInput.show();
                            }
                        });
                    } catch (Exception e) {
                        logger.error("Ошибка подсказок", e);
                    }
                }).start();
            } else {
                Platform.runLater(() -> cityInput.getItems().clear());
            }
        });

        cityInput.setOnAction(e -> {
            String selected = cityInput.getValue();
            if (selected != null && !selected.isEmpty()) {
                onSearchClicked();
            }
        });
    }

    private void loadLastCity() {
        double[] last = dbService.getLastCity();
        if (last != null) {
            currentLat = last[0];
            currentLon = last[1];
            logger.info("Загружен последний город из БД");
            try {
                displayCurrentWeather(apiService.getCurrentWeather(currentLat, currentLon));
                displayForecast(apiService.get4DayForecast(currentLat, currentLon));
            } catch (Exception e) {
                logger.error("Не удалось загрузить погоду для последнего города", e);
            }
        }
    }

    public void onSearchClicked() {
        String query = cityInput.getValue() != null ? cityInput.getValue() : cityInput.getEditor().getText();
        if (query == null || query.trim().isEmpty()) {
            showError("Введите название города");
            return;
        }
        query = query.trim();
        // убираем ", RU" если выбрано из подсказок
        if (query.contains(",")) query = query.substring(0, query.indexOf(",")).trim();

        try {
            logger.info("Пользователь ищет город: {}", query);
            var coords = apiService.searchCityCoordinates(query);
            currentLat = coords.get("lat").getAsDouble();
            currentLon = coords.get("lon").getAsDouble();
            String officialName = coords.get("name").getAsString();

            CurrentWeather weather = apiService.getCurrentWeather(currentLat, currentLon);
            displayCurrentWeather(weather);
            displayForecast(apiService.get4DayForecast(currentLat, currentLon));

            cityInput.setValue(officialName);
            dbService.saveLastCity(officialName, currentLat, currentLon);
            logger.info("Успешно отображена погода для: {}", officialName);
        } catch (Exception e) {
            logger.error("Ошибка при поиске города '{}'", query, e);
            showError("Город не найден или ошибка сети:\n" + e.getMessage());
        }
    }

    public void onAddToFavClicked() {
        String city = cityInput.getValue();
        if (city == null || city.isEmpty() || currentLat == 0) {
            showError("Сначала найдите город");
            return;
        }
        dbService.addFavorite(city, currentLat, currentLon);
        refreshFavoritesList();
    }

    public void onRemoveFromFavClicked() {
        String selected = favoritesList.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Выберите город в списке");
            return;
        }
        dbService.removeFavorite(selected);
        refreshFavoritesList();
    }

    public void onFavoriteSelected() {
        String selected = favoritesList.getSelectionModel().getSelectedItem();
        if (selected != null) {
            cityInput.setValue(selected);
            onSearchClicked();
        }
    }

    private void displayCurrentWeather(CurrentWeather w) {
        cityNameLabel.setText(w.cityName());
        tempLabel.setText(String.format("%.1f°C (ощущается как %.1f°C)", w.temp(), w.feelsLike()));
        descLabel.setText(capitalize(w.description()));
        weatherIcon.setImage(new Image(
                "https://openweathermap.org/img/wn/" + w.iconCode() + "@2x.png", true));

        String precip = w.precipitation() > 0
                ? String.format("%.1f мм", w.precipitation())
                : "нет";

        detailsLabel.setText(String.format(
                "🌡️ Мин/Макс: %.1f / %.1f°C\n" +
                        "💧 Влажность: %d%%    ☁️ Облачность: %d%%\n" +
                        "🌬️ Ветер: %.1f м/с (%.0f°)    📉 Давление: %d гПа\n" +
                        "🌧️ Осадки: %s",
                w.tempMin(), w.tempMax(),
                w.humidity(), w.clouds(),
                w.windSpeed(), w.windDeg(),
                w.pressure(),
                precip));
    }

    private void displayForecast(List<ForecastDay> forecast) {
        forecastBox.getChildren().clear();
        for (ForecastDay day : forecast) {
            HBox row = new HBox(10);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setPadding(new Insets(5));
            row.setStyle("-fx-background-color: #f4f4f4; -fx-background-radius: 8;");

            Label dateLbl = new Label(day.date());
            dateLbl.setStyle("-fx-font-weight: bold; -fx-min-width: 60px;");

            ImageView icon = new ImageView(new Image(
                    "https://openweathermap.org/img/wn/" + day.iconCode() + "@2x.png", true));
            icon.setFitHeight(40);
            icon.setFitWidth(40);

            Label tempLbl = new Label(String.format("%.1fВ°C", day.temp()));
            tempLbl.setStyle("-fx-min-width: 60px;");

            Label descLbl = new Label(capitalize(day.description()));

            row.getChildren().addAll(dateLbl, icon, tempLbl, descLbl);
            forecastBox.getChildren().add(row);
        }
    }

    private void refreshFavoritesList() {
        favoritesList.getItems().setAll(dbService.getFavoriteCities());
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return s.substring(0, 1).toUpperCase() + s.substring(1);
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Ошибка");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
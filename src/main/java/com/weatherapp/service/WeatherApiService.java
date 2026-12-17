package com.weatherapp.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.weatherapp.exception.WeatherAppException;
import com.weatherapp.model.CurrentWeather;
import com.weatherapp.model.ForecastDay;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class WeatherApiService {
    private static final Logger logger = LoggerFactory.getLogger(WeatherApiService.class);
    private final String apiKey;
    private final HttpClient httpClient = HttpClient.newHttpClient();

    public WeatherApiService(String apiKey) {
        this.apiKey = apiKey;
    }

    public List<String> searchCitySuggestions(String query) {
        String encoded = URLEncoder.encode(query, StandardCharsets.UTF_8);
        String url = "http://api.openweathermap.org/geo/1.0/direct?q=" + encoded
                + "&limit=5&appid=" + apiKey;
        String response = makeRequest(url);
        JsonArray array = JsonParser.parseString(response).getAsJsonArray();
        List<String> suggestions = new ArrayList<>();
        for (int i = 0; i < array.size(); i++) {
            JsonObject obj = array.get(i).getAsJsonObject();
            String name = obj.get("name").getAsString();
            String country = obj.has("country") ? obj.get("country").getAsString() : "";
            suggestions.add(name + ", " + country);
        }
        logger.info("Найдено {} подсказок для '{}'", suggestions.size(), query);
        return suggestions;
    }

    public JsonObject searchCityCoordinates(String query) {
        String encoded = URLEncoder.encode(query, StandardCharsets.UTF_8);
        String url = "http://api.openweathermap.org/geo/1.0/direct?q=" + encoded
                + "&limit=1&appid=" + apiKey;
        String response = makeRequest(url);
        JsonArray array = JsonParser.parseString(response).getAsJsonArray();
        if (array.isEmpty()) throw new WeatherAppException("Город не найден");
        return array.get(0).getAsJsonObject();
    }

    public CurrentWeather getCurrentWeather(double lat, double lon) {
        String url = String.format(
                "https://api.openweathermap.org/data/2.5/weather?lat=%f&lon=%f&units=metric&lang=ru&appid=%s",
                lat, lon, apiKey);
        JsonObject json = JsonParser.parseString(makeRequest(url)).getAsJsonObject();

        JsonObject main = json.getAsJsonObject("main");
        JsonObject wind = json.getAsJsonObject("wind");
        JsonObject weather = json.getAsJsonArray("weather").get(0).getAsJsonObject();

        // Безопасное чтение clouds
        int clouds = 0;
        if (json.has("clouds") && json.getAsJsonObject("clouds").has("all")) {
            clouds = json.getAsJsonObject("clouds").get("all").getAsInt();
        }

        // Безопасное чтение осадков
        double precipitation = 0;
        if (json.has("rain")) {
            JsonObject rain = json.getAsJsonObject("rain");
            if (rain.has("1h")) precipitation = rain.get("1h").getAsDouble();
            else if (rain.has("3h")) precipitation = rain.get("3h").getAsDouble();
        } else if (json.has("snow")) {
            JsonObject snow = json.getAsJsonObject("snow");
            if (snow.has("1h")) precipitation = snow.get("1h").getAsDouble();
            else if (snow.has("3h")) precipitation = snow.get("3h").getAsDouble();
        }

        // Безопасное чтение направления ветра (может отсутствовать при слабом ветре)
        double windDeg = 0;
        if (wind.has("deg")) {
            windDeg = wind.get("deg").getAsDouble();
        }

        return new CurrentWeather(
                json.get("name").getAsString(),
                main.get("temp").getAsDouble(),
                main.get("feels_like").getAsDouble(),
                main.get("temp_min").getAsDouble(),
                main.get("temp_max").getAsDouble(),
                main.get("humidity").getAsInt(),
                main.get("pressure").getAsInt(),
                wind.get("speed").getAsDouble(),
                windDeg,
                clouds,
                precipitation,
                weather.get("description").getAsString(),
                weather.get("icon").getAsString()
        );
    }

    public List<ForecastDay> get4DayForecast(double lat, double lon) {
        String url = String.format(
                "https://api.openweathermap.org/data/2.5/forecast?lat=%f&lon=%f&units=metric&lang=ru&appid=%s",
                lat, lon, apiKey);
        JsonObject json = JsonParser.parseString(makeRequest(url)).getAsJsonObject();
        JsonArray list = json.getAsJsonArray("list");

        List<ForecastDay> forecast = new ArrayList<>();
        for (int i = 0; i < list.size() && forecast.size() < 4; i++) {
            JsonObject item = list.get(i).getAsJsonObject();
            String dateTime = item.get("dt_txt").getAsString();
            String day = dateTime.substring(0, 10);
            int hour = Integer.parseInt(dateTime.substring(11, 13));
            boolean alreadyAdded = forecast.stream().anyMatch(f -> f.date().equals(day.substring(5, 10).replace("-", ".")));
            if (hour >= 12 && !alreadyAdded)  {
                JsonObject main = item.getAsJsonObject("main");
                JsonObject weather = item.getAsJsonArray("weather").get(0).getAsJsonObject();
                forecast.add(new ForecastDay(
                        dateTime.substring(5, 10).replace("-", "."),
                        main.get("temp").getAsDouble(),
                        weather.get("icon").getAsString(),
                        weather.get("description").getAsString()
                ));
            }
        }
        return forecast;
    }

    private String makeRequest(String url) {
        try {
            logger.info("GET {}", url.replaceAll("appid=[^&]+", "appid=***"));
            HttpRequest request = HttpRequest.newBuilder().uri(URI.create(url)).GET().build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 401) {
                throw new WeatherAppException("Неверный API-ключ (401). Подожди 15 минут после регистрации.");
            }
            if (response.statusCode() != 200) {
                throw new WeatherAppException("Ошибка API: HTTP " + response.statusCode());
            }
            return response.body();
        } catch (WeatherAppException e) {
            throw e;
        } catch (Exception e) {
            logger.error("Сетевая ошибка при запросе", e);
            throw new WeatherAppException("Не удалось подключиться к сервису погоды", e);
        }
    }
}

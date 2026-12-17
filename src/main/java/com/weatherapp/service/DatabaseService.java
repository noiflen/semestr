package com.weatherapp.service;

import com.weatherapp.exception.WeatherAppException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class DatabaseService {
    private static final Logger logger = LoggerFactory.getLogger(DatabaseService.class);
    private final String url;

    public DatabaseService(String url) {
        this.url = url;
        initDb();
    }

    private void initDb() {
        String sqlFavorites = "CREATE TABLE IF NOT EXISTS favorites (" +
                "id INT AUTO_INCREMENT PRIMARY KEY, " +
                "city_name VARCHAR(100) NOT NULL UNIQUE, " +
                "lat DOUBLE, lon DOUBLE)";
        String sqlLast = "CREATE TABLE IF NOT EXISTS last_city (" +
                "id INT PRIMARY KEY, " +
                "city_name VARCHAR(100), " +
                "lat DOUBLE, lon DOUBLE)";
        try (Connection conn = DriverManager.getConnection(url, "sa", "");
             Statement stmt = conn.createStatement()) {
            stmt.execute(sqlFavorites);
            stmt.execute(sqlLast);
            logger.info("Таблицы favorites и last_city готовы");
        } catch (SQLException e) {
            logger.error("Критическая ошибка инициализации БД", e);
            throw new WeatherAppException("Не удалось инициализировать базу данных", e);
        }
    }

    public void addFavorite(String cityName, double lat, double lon) {
        String sql = "MERGE INTO favorites (city_name, lat, lon) KEY(city_name) VALUES (?, ?, ?)";
        try (Connection conn = DriverManager.getConnection(url, "sa", "");
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, cityName);
            pstmt.setDouble(2, lat);
            pstmt.setDouble(3, lon);
            pstmt.executeUpdate();
            logger.info("Город '{}' добавлен в избранное", cityName);
        } catch (SQLException e) {
            logger.error("Ошибка при добавлении города в БД: {}", cityName, e);
        }
    }

    public void removeFavorite(String cityName) {
        String sql = "DELETE FROM favorites WHERE city_name = ?";
        try (Connection conn = DriverManager.getConnection(url, "sa", "");
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, cityName);
            pstmt.executeUpdate();
            logger.info("Город '{}' удалён из избранного", cityName);
        } catch (SQLException e) {
            logger.error("Ошибка при удалении города: {}", cityName, e);
        }
    }

    public List<String> getFavoriteCities() {
        List<String> cities = new ArrayList<>();
        String sql = "SELECT city_name FROM favorites ORDER BY id";
        try (Connection conn = DriverManager.getConnection(url, "sa", "");
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                cities.add(rs.getString("city_name"));
            }
            logger.info("Загружено {} избранных городов", cities.size());
        } catch (SQLException e) {
            logger.error("Ошибка чтения избранных городов", e);
        }
        return cities;
    }

    public void saveLastCity(String cityName, double lat, double lon) {
        String sql = "MERGE INTO last_city (id, city_name, lat, lon) KEY(id) VALUES (1, ?, ?, ?)";
        try (Connection conn = DriverManager.getConnection(url, "sa", "");
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, cityName);
            pstmt.setDouble(2, lat);
            pstmt.setDouble(3, lon);
            pstmt.executeUpdate();
            logger.info("Последний город сохранён: {}", cityName);
        } catch (SQLException e) {
            logger.error("Ошибка сохранения последнего города", e);
        }
    }

    public double[] getLastCity() {
        String sql = "SELECT lat, lon FROM last_city WHERE id = 1";
        try (Connection conn = DriverManager.getConnection(url, "sa", "");
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) {
                return new double[]{rs.getDouble("lat"), rs.getDouble("lon")};
            }
        } catch (SQLException e) {
            logger.error("Ошибка чтения последнего города", e);
        }
        return null;
    }
}
package com.weatherapp.model;

public record CurrentWeather(
        String cityName,
        double temp,
        double feelsLike,
        double tempMin,
        double tempMax,
        int humidity,
        int pressure,
        double windSpeed,
        double windDeg,
        int clouds,
        double precipitation,
        String description,
        String iconCode
) {}


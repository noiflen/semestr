package com.weatherapp.model;

public record ForecastDay(
        String date,
        double temp,
        String description,
        String iconCode
) {}

package fr._42.aggregatorapplication.dto;

public record CovidData(
        String country,
        String iso,
        String date,
        long confirmed,
        long deaths,
        long recovered,
        long active,
        double fatalityRate
) {
}

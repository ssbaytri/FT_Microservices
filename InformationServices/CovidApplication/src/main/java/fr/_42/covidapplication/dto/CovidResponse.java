package fr._42.covidapplication.dto;

public record CovidResponse(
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

package fr._42.aggregatorapplication.dto;

public record AggregatedResponse(
        CountryData country,
        CovidData covid
) {
}

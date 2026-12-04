package fr._42.aggregatorapplication.dto;

public record CountryData(
        String name,
        String capital,
        long population,
        double area,
        String areaCode
) {
}

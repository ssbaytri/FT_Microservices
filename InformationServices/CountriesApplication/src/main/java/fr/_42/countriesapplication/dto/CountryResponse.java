package fr._42.countriesapplication.dto;

public record CountryResponse(
        String name,
        String capital,
        long population,
        double area,
        String areaCode
) {
}

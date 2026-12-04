package fr._42.aggregatorapplication.exception;

public class CountryNotFoundException extends RuntimeException {

    public CountryNotFoundException(String countryName) {
        super("Country not found: " + countryName);
    }
}

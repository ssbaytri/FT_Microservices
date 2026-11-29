package fr._42.countriesapplication.service;

import fr._42.countriesapplication.dto.CountriesResponse;
import fr._42.countriesapplication.dto.CountryObject;
import fr._42.countriesapplication.dto.CountryResponse;
import fr._42.countriesapplication.exception.CountryNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;

@Service
public class CountryService {

    private final RestClient restClient;

    public CountryService(@Value("${restcountries.api.base-url}") String baseUrl,
                          @Value("${restcountries.api.token}") String token) {
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .build();
    }

    public CountryResponse getCountry(String countryName) {
        CountriesResponse response = restClient.get()
                .uri("/countries/v5/names.common?q={query}", countryName)
                .retrieve()
                .body(CountriesResponse.class);

        List<CountryObject> objects = response != null && response.data() != null
                ? response.data().objects() : null;
        if (objects == null || objects.isEmpty()) {
            throw new CountryNotFoundException(countryName);
        }
        return toResponse(pickExactMatch(objects, countryName));
    }

    /*
     * The v5 search endpoint performs a substring match, so it can return
     * several countries. Prefer the one whose common name matches the
     * request exactly, and fall back to the first result otherwise.
     */
    private CountryObject pickExactMatch(List<CountryObject> objects, String countryName) {
        return objects.stream()
                .filter(object -> object.names() != null
                        && countryName.equalsIgnoreCase(object.names().common()))
                .findFirst()
                .orElse(objects.get(0));
    }

    private CountryResponse toResponse(CountryObject object) {
        String name = object.names() != null ? object.names().common() : null;
        String capital = object.capitals() != null && !object.capitals().isEmpty()
                ? object.capitals().get(0).name() : null;
        String areaCode = object.callingCodes() != null && !object.callingCodes().isEmpty()
                ? "+" + object.callingCodes().get(0) : null;
        double area = object.area() != null ? object.area().kilometers() : 0.0;
        return new CountryResponse(name, capital, object.population(), area, areaCode);
    }
}

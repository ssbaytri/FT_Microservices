package fr._42.countriesapplication.controller;

import fr._42.countriesapplication.dto.CountryResponse;
import fr._42.countriesapplication.service.CountryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/countries-management/countries")
public class CountryController {

    private final CountryService countryService;

    public CountryController(CountryService countryService) {
        this.countryService = countryService;
    }

    @GetMapping("/{country-name}")
    public CountryResponse getCountry(@PathVariable("country-name") String countryName) {
        return countryService.getCountry(countryName);
    }
}

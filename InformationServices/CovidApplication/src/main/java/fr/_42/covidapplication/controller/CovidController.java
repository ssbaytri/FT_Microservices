package fr._42.covidapplication.controller;

import fr._42.covidapplication.dto.CovidResponse;
import fr._42.covidapplication.service.CovidService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/covid-management/countries")
public class CovidController {

    private final CovidService covidService;

    public CovidController(CovidService covidService) {
        this.covidService = covidService;
    }

    @GetMapping("/{country-name}")
    public CovidResponse getCovidStats(@PathVariable("country-name") String countryName) {
        return covidService.getCovidStats(countryName);
    }
}

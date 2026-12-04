package fr._42.aggregatorapplication.controller;

import fr._42.aggregatorapplication.dto.AggregatedResponse;
import fr._42.aggregatorapplication.service.AggregatorService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/information-management/countries")
public class AggregatorController {

    private final AggregatorService aggregatorService;

    public AggregatorController(AggregatorService aggregatorService) {
        this.aggregatorService = aggregatorService;
    }

    @GetMapping("/{country-name}")
    public AggregatedResponse getInformation(@PathVariable("country-name") String countryName) {
        return aggregatorService.getInformation(countryName);
    }
}

package fr._42.countriesapplication.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CountriesResponse(Data data) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Data(List<CountryObject> objects) {
    }
}

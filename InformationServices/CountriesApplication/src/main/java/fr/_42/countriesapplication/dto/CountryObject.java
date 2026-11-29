package fr._42.countriesapplication.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CountryObject(
        Names names,
        List<Capital> capitals,
        long population,
        Area area,
        @JsonProperty("calling_codes") List<String> callingCodes
) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Names(String common) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Capital(String name) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Area(double kilometers) {
    }
}

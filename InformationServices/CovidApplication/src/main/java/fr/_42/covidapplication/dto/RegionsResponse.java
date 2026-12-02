package fr._42.covidapplication.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record RegionsResponse(@JsonProperty("data") List<Region> data) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Region(String iso, String name) {
    }
}

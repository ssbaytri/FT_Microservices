package fr._42.covidapplication.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CovidReportResponse(Data data) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Data(
            String date,
            long confirmed,
            long deaths,
            long recovered,
            long active,
            @JsonProperty("fatality_rate") double fatalityRate
    ) {
    }
}

package fr._42.covidapplication.service;

import fr._42.covidapplication.dto.CovidReportResponse;
import fr._42.covidapplication.dto.CovidResponse;
import fr._42.covidapplication.dto.RegionsResponse;
import fr._42.covidapplication.exception.CountryNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class CovidService {

    private final RestClient restClient;
    private final Map<String, String> nameToIso = new HashMap<>();
    private final Map<String, String> isoToName = new HashMap<>();
    private boolean regionsLoaded = false;

    public CovidService(@Value("${covid.api.base-url}") String baseUrl) {
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .build();
    }

    public CovidResponse getCovidStats(String countryName) {
        loadRegionsOnce();
        String iso = resolveIso(countryName);
        CovidReportResponse report = restClient.get()
                .uri("/api/reports/total?iso={iso}", iso)
                .retrieve()
                .body(CovidReportResponse.class);

        if (report == null || report.data() == null) {
            throw new CountryNotFoundException(countryName);
        }
        CovidReportResponse.Data data = report.data();
        return new CovidResponse(isoToName.get(iso), iso, data.date(), data.confirmed(),
                data.deaths(), data.recovered(), data.active(), data.fatalityRate());
    }

    /*
     * The region list is static reference data: load it once into memory on
     * first use and keep it for the lifetime of the application.
     * If the call fails, nothing is cached and the next request retries.
     */
    private synchronized void loadRegionsOnce() {
        if (regionsLoaded) {
            return;
        }
        RegionsResponse response = restClient.get()
                .uri("/api/regions")
                .retrieve()
                .body(RegionsResponse.class);

        List<RegionsResponse.Region> regions = response != null ? response.data() : null;
        if (regions == null) {
            return;
        }
        for (RegionsResponse.Region region : regions) {
            if (region.iso() == null || region.name() == null) {
                continue;
            }
            String iso = region.iso().toUpperCase(Locale.ROOT);
            isoToName.put(iso, region.name());
            nameToIso.putIfAbsent(region.name().toLowerCase(Locale.ROOT), iso);
        }
        regionsLoaded = true;
    }

    /*
     * Accepts either an ISO code known to /api/regions or an exact
     * (case-insensitive) country name from that same list.
     */
    private String resolveIso(String countryName) {
        String upper = countryName.toUpperCase(Locale.ROOT);
        if (isoToName.containsKey(upper)) {
            return upper;
        }
        String iso = nameToIso.get(countryName.toLowerCase(Locale.ROOT));
        if (iso == null) {
            throw new CountryNotFoundException(countryName);
        }
        return iso;
    }
}

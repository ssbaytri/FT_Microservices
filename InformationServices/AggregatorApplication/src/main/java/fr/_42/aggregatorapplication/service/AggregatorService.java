package fr._42.aggregatorapplication.service;

import fr._42.aggregatorapplication.dto.AggregatedResponse;
import fr._42.aggregatorapplication.dto.CountryData;
import fr._42.aggregatorapplication.dto.CovidData;
import fr._42.aggregatorapplication.exception.CountryNotFoundException;
import fr._42.aggregatorapplication.exception.UpstreamServiceException;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Service
public class AggregatorService {

    private static final String COUNTRIES_SERVICE = "http://COUNTRIESAPPLICATION";
    private static final String COVID_SERVICE = "http://COVIDAPPLICATION";

    private final RestClient restClient;

    public AggregatorService(RestClient.Builder loadBalancedRestClientBuilder) {
        this.restClient = loadBalancedRestClientBuilder.build();
    }

    public AggregatedResponse getInformation(String countryName) {
        try {
            CountryData country = restClient.get()
                    .uri(COUNTRIES_SERVICE + "/countries-management/countries/{name}", countryName)
                    .retrieve()
                    .body(CountryData.class);

            CovidData covid = restClient.get()
                    .uri(COVID_SERVICE + "/covid-management/countries/{name}", countryName)
                    .retrieve()
                    .body(CovidData.class);

            return new AggregatedResponse(country, covid);
        } catch (HttpClientErrorException.NotFound exception) {
            throw new CountryNotFoundException(countryName);
        } catch (RestClientException exception) {
            throw new UpstreamServiceException(exception.getMessage());
        }
    }
}

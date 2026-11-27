package com.macropadsmaker.cad;

import com.macropadsmaker.config.AppProperties;
import com.macropadsmaker.exception.ApiException;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

/** Cliente HTTP interno hacia el servicio CAD en Python. */
@Component
public class CadClient {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CadResponse(boolean ok, List<Map<String, Object>> checks, Map<String, Object> meta,
                              Map<String, String> files) {}

    private final RestClient client;

    public CadClient(AppProperties props) {
        var f = new SimpleClientHttpRequestFactory();
        f.setConnectTimeout(Duration.ofSeconds(5));
        f.setReadTimeout(Duration.ofSeconds(props.cad().timeoutSeconds()));
        this.client = RestClient.builder().baseUrl(props.cad().url()).requestFactory(f).build();
    }

    public CadResponse generate(Map<String, Object> params) {
        try {
            return client.post().uri("/generate").contentType(MediaType.APPLICATION_JSON).body(params)
                    .retrieve().body(CadResponse.class);
        } catch (HttpStatusCodeException e) {
            if (e.getStatusCode().value() == 422)
                throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Parámetros no válidos: " + e.getResponseBodyAsString());
            throw new ApiException(HttpStatus.BAD_GATEWAY, "El servicio CAD respondió " + e.getStatusCode().value());
        } catch (ResourceAccessException e) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Servicio CAD no disponible");
        }
    }

    public Map<?, ?> catalog() {
        return client.get().uri("/catalog").retrieve().body(Map.class);
    }
}

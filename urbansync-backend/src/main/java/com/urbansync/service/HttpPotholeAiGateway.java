package com.urbansync.service;

import com.urbansync.config.AppProperties;
import com.urbansync.dto.AiPredictionResult;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

@Component
public class HttpPotholeAiGateway implements PotholeAiGateway {

    private final RestClient restClient;

    public HttpPotholeAiGateway(AppProperties properties, RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder
                .baseUrl(properties.getAi().getBaseUrl())
                .build();
    }

    @Override
    public AiPredictionResult predict(byte[] imageBytes, String filename, String contentType) {
        HttpHeaders partHeaders = new HttpHeaders();
        partHeaders.setContentType(MediaType.parseMediaType(contentType));

        ByteArrayResource fileResource = new ByteArrayResource(imageBytes) {
            @Override
            public String getFilename() {
                return filename;
            }
        };

        MultiValueMap<String, Object> multipartBody = new LinkedMultiValueMap<>();
        multipartBody.add("file", new HttpEntity<>(fileResource, partHeaders));

        AiPredictionResult result = restClient.post()
                .uri("/predict")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(multipartBody)
                .retrieve()
                .body(AiPredictionResult.class);

        if (result == null) {
            throw new IllegalStateException("AI service returned an empty prediction response.");
        }
        return result;
    }
}

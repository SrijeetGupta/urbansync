package com.urbansync;

import com.urbansync.config.AiRestClientConfig;
import com.urbansync.config.AppProperties;
import com.urbansync.dto.AiPredictionResult;
import com.urbansync.service.HttpPotholeAiGateway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.client.RestClientTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.client.MockRestServiceServer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@RestClientTest(
        value = HttpPotholeAiGateway.class,
        excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = AiRestClientConfig.class)
)
@EnableConfigurationProperties(AppProperties.class)
@TestPropertySource(properties = {
        "app.ai.base-url=http://localhost:8000",
        "app.ai.connect-timeout-ms=5000",
        "app.ai.read-timeout-ms=10000"
})
class HttpPotholeAiGatewayTest {

    @Autowired
    private HttpPotholeAiGateway gateway;

    @Autowired
    private MockRestServiceServer server;

    @Test
    void postsMultipartFileToFastApiPredictAndParsesResponse() {
        server.expect(requestTo("http://localhost:8000/predict"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Content-Type", containsString("multipart/form-data")))
                .andExpect(content().string(containsString("name=\"file\"")))
                .andExpect(content().string(containsString("filename=\"IMG-123.jpg\"")))
                .andRespond(withSuccess("""
                        {"score": 68, "level": "High", "count": 2}
                        """, MediaType.APPLICATION_JSON));

        AiPredictionResult result = gateway.predict(new byte[]{1, 2, 3}, "IMG-123.jpg", "image/jpeg");

        assertThat(result.score()).isEqualTo(68);
        assertThat(result.level()).isEqualTo("High");
        assertThat(result.count()).isEqualTo(2);
        server.verify();
    }
}

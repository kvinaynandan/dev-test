package com.example.authorhistory.config;

import java.net.http.HttpClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Builds the single {@link RestClient} shared by all jsonmock clients
 * (base URL and timeouts come from {@link JsonMockProperties}).
 */
@Configuration(proxyBeanMethods = false)
public class RestClientConfig {

    @Bean
    RestClient jsonMockRestClient(RestClient.Builder builder, JsonMockProperties properties) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(properties.connectTimeout())
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.readTimeout());

        return builder
                .baseUrl(properties.baseUrl().toString())
                .requestFactory(requestFactory)
                .build();
    }
}

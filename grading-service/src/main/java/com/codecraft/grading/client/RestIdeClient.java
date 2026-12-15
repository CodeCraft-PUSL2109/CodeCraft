package com.codecraft.grading.client;

import com.codecraft.grading.config.GradingProperties;
import com.codecraft.grading.config.RestClientConfig;
import com.codecraft.grading.dto.remote.ExecutionRequest;
import com.codecraft.grading.dto.remote.ExecutionResponse;
import com.codecraft.grading.dto.remote.RemoteError;
import com.codecraft.grading.exception.BadRequestException;
import com.codecraft.grading.exception.ServiceUnavailableException;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;
import java.util.List;

@Component
public class RestIdeClient implements IdeClient {

    private final RestClient http;

    public RestIdeClient(@LoadBalanced RestClient.Builder builder, GradingProperties properties) {
        this.http = builder.clone()
                .requestFactory(RestClientConfig.requestFactory(Duration.ofSeconds(properties.ideTimeoutSeconds())))
                .build();
    }

    @Override
    public ExecutionResponse execute(String sourceCode, List<String> inputs) {
        try {
            ExecutionResponse response = http.post()
                    .uri("http://ide-service/ide/execute")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new ExecutionRequest("java", sourceCode, inputs))
                    .retrieve()
                    .body(ExecutionResponse.class);
            if (response == null) {
                throw new ServiceUnavailableException("The IDE service sent back an empty answer.");
            }
            return response;
        } catch (HttpClientErrorException e) {
            throw new BadRequestException(messageFrom(e, "The code could not be run as it was sent."));
        } catch (HttpServerErrorException e) {
            throw new ServiceUnavailableException(messageFrom(e, "The code runner is not available right now. Please try again."));
        } catch (RestClientException | IllegalStateException e) {
            throw new ServiceUnavailableException("The IDE service is not available right now. Please try again.");
        }
    }

    private static String messageFrom(RestClientResponseException e, String fallback) {
        try {
            RemoteError body = e.getResponseBodyAs(RemoteError.class);
            if (body != null && body.message() != null && !body.message().isBlank()) {
                return body.message();
            }
        } catch (RuntimeException ignored) {
        }
        return fallback;
    }
}

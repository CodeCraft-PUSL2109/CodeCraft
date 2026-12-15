package com.codecraft.grading.client;

import com.codecraft.grading.dto.remote.GradingSpec;
import com.codecraft.grading.exception.NotFoundException;
import com.codecraft.grading.exception.ServiceUnavailableException;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class RestLessonClient implements LessonClient {

    private final RestClient http;

    public RestLessonClient(@LoadBalanced RestClient.Builder builder) {
        this.http = builder.build();
    }

    @Override
    public GradingSpec fetchGradingSpec(Long lessonId) {
        try {
            GradingSpec spec = http.get()
                    .uri("http://lesson-service/internal/lessons/{id}/grading", lessonId)
                    .retrieve()
                    .body(GradingSpec.class);
            if (spec == null) {
                throw new ServiceUnavailableException("The lesson service sent back an empty answer.");
            }
            return spec;
        } catch (HttpClientErrorException.NotFound e) {
            throw new NotFoundException("Lesson " + lessonId + " was not found.");
        } catch (RestClientException | IllegalStateException e) {
            throw new ServiceUnavailableException("The lesson service is not available right now. Please try again.");
        }
    }
}

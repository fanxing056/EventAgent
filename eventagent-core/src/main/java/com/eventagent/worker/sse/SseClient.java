package com.eventagent.worker.sse;

import com.eventagent.config.EventAgentProperties;
import com.eventagent.dto.ProcessingResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.util.Arrays;
import java.util.Map;

@Slf4j
@Component
public class SseClient {

    private final RestTemplate restTemplate;
    private final EventAgentProperties properties;

    public SseClient(RestTemplate restTemplate, EventAgentProperties properties) {
        this.restTemplate = restTemplate;
        this.properties = properties;
    }

    public ProcessingResult processSseRequest(Map<String, Object> payload) {
        String url = (String) payload.get("url");

        if (url == null) {
            return ProcessingResult.failure("Missing URL in payload");
        }

        try {
            // Set up request factory with timeout
            SimpleClientHttpRequestFactory factory =
                    (SimpleClientHttpRequestFactory) restTemplate.getRequestFactory();
            int timeoutMinutes = properties.getWorker().getMaxProcessingMinutes();
            factory.setConnectTimeout(30000);
            factory.setReadTimeout(timeoutMinutes * 60 * 1000);

            // Execute request
            String response = restTemplate.execute(
                    url,
                    HttpMethod.GET,
                    null,
                    clientHttpResponse -> {
                        String contentType = clientHttpResponse.getHeaders().getContentType() != null
                                ? clientHttpResponse.getHeaders().getContentType().toString()
                                : "";
                        if (!contentType.contains("text/event-stream")) {
                            log.warn("Response content-type is not text/event-stream: {}", contentType);
                        }
                        return new String(clientHttpResponse.getBody().readAllBytes());
                    }
            );

            if (response == null || response.isEmpty()) {
                return ProcessingResult.success("Empty response");
            }

            return processSseStream(response, url);

        } catch (HttpStatusCodeException e) {
            return ProcessingResult.failure(
                    "HTTP error: " + e.getStatusCode() + " - " + e.getResponseBodyAsString()
            );
        } catch (ResourceAccessException e) {
            return ProcessingResult.failure(
                    "Timeout or connection error: " + e.getMessage()
            );
        } catch (Exception e) {
            return ProcessingResult.failure(
                    "SSE processing error: " + e.getMessage()
            );
        }
    }

    private ProcessingResult processSseStream(String sseData, String url) {
        try {
            StringBuilder result = new StringBuilder();
            String[] events = sseData.split("\n\n");

            for (String event : events) {
                if (event.startsWith("data:")) {
                    String data = event.substring(5).trim();
                    if (!data.isEmpty()) {
                        result.append(data);
                    }
                }
            }

            return ProcessingResult.success(result.toString());

        } catch (Exception e) {
            log.error("Error parsing SSE stream from {}", url, e);
            return ProcessingResult.failure("Failed to parse SSE response");
        }
    }
}

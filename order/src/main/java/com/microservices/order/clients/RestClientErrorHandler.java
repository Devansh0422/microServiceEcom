package com.microservices.order.clients;

import com.microservices.order.exception.DownstreamServiceException;
import com.microservices.order.exception.ResourceNotFoundException;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.util.StreamUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

public final class RestClientErrorHandler {

    private RestClientErrorHandler() {
    }

    public static void handleError(String serviceName, HttpRequest request, ClientHttpResponse response) throws IOException {
        HttpStatusCode status = response.getStatusCode();
        String body = StreamUtils.copyToString(response.getBody(), StandardCharsets.UTF_8).trim();
        String message = body.isEmpty()
                ? serviceName + " returned " + status
                : body;

        if (status.value() == HttpStatus.NOT_FOUND.value()) {
            throw new ResourceNotFoundException(body.isEmpty() ? serviceName + " resource not found" : body);
        }
        if (status.is5xxServerError()) {
            throw new DownstreamServiceException(HttpStatus.BAD_GATEWAY, message);
        }
        throw new DownstreamServiceException(status, message);
    }
}

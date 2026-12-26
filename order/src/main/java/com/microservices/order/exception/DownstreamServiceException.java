package com.microservices.order.exception;

import org.springframework.http.HttpStatusCode;

public class DownstreamServiceException extends RuntimeException {

    private final HttpStatusCode status;

    public DownstreamServiceException(HttpStatusCode status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatusCode getStatus() {
        return status;
    }
}

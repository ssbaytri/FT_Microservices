package fr._42.aggregatorapplication.exception;

public class UpstreamServiceException extends RuntimeException {

    public UpstreamServiceException(String message) {
        super("Upstream service unavailable: " + message);
    }
}

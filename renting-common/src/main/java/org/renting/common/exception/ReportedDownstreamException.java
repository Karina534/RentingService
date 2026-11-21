package org.renting.common.exception;

public class ReportedDownstreamException extends RuntimeException {

    public ReportedDownstreamException(String dependency, int statusCode, Throwable cause) {
        super("Downstream service " + dependency + " returned HTTP " + statusCode, cause);
    }
}

package com.yatramitra.planner.client;

/** A downstream service we cannot plan without is down or too slow. Mapped to HTTP 503. */
public class DependencyUnavailableException extends RuntimeException {

    private final String dependency;

    public DependencyUnavailableException(String dependency, Throwable cause) {
        super(dependency + " is unavailable: " + cause.getMessage(), cause);
        this.dependency = dependency;
    }

    public String getDependency() {
        return dependency;
    }
}

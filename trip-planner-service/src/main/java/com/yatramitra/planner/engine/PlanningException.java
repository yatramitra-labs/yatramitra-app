package com.yatramitra.planner.engine;

/** Thrown for requests that can never be planned (unknown city, same from/to, etc.). */
public class PlanningException extends RuntimeException {

    public PlanningException(String message) {
        super(message);
    }
}

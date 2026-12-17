package com.yatramitra.planner.engine;

/**
 * Meal slots with preferred time and the latest time we still serve it (minutes of the day).
 */
public enum Meal {
    BREAKFAST("Breakfast", 8 * 60, 7 * 60, 9 * 60 + 45, 30),
    LUNCH("Lunch", 13 * 60, 12 * 60 + 15, 14 * 60 + 45, 45),
    SNACKS("Evening snacks", 17 * 60, 16 * 60 + 15, 17 * 60 + 45, 20),
    DINNER("Dinner", 20 * 60 + 30, 19 * 60 + 45, 22 * 60 + 30, 45);

    private final String label;
    private final int preferred;
    private final int windowStart;
    private final int windowEnd;
    private final int durationMinutes;

    Meal(String label, int preferred, int windowStart, int windowEnd, int durationMinutes) {
        this.label = label;
        this.preferred = preferred;
        this.windowStart = windowStart;
        this.windowEnd = windowEnd;
        this.durationMinutes = durationMinutes;
    }

    public String label() { return label; }
    public int preferred() { return preferred; }
    public int windowStart() { return windowStart; }
    public int windowEnd() { return windowEnd; }
    public int durationMinutes() { return durationMinutes; }
}

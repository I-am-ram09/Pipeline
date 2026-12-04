package com.ram.pipeline.model;

/** Small helper for turning computed numbers back into clean text. */
public final class Numbers {
    private Numbers() {}

    /** 12.0 becomes "12", 12.3456789 becomes "12.3457". */
    public static String format(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            return String.valueOf(value);
        }
        double rounded = Math.round(value * 10000.0) / 10000.0;
        if (rounded == Math.rint(rounded)) {
            return String.valueOf((long) rounded);
        }
        return String.valueOf(rounded);
    }
}

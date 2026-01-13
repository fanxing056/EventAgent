package com.eventagent.util;

import java.util.Random;

public class JitterUtil {

    private static final Random random = new Random();

    public static long randomJitter(double jitterFraction) {
        if (jitterFraction <= 0 || jitterFraction > 1) {
            throw new IllegalArgumentException("Jitter fraction must be between 0 and 1");
        }

        double jitter = (random.nextDouble() * 2 - 1) * jitterFraction;
        return (long) (jitter * 1000);
    }

    public static long applyJitter(long delaySeconds, double jitterFraction) {
        long baseMillis = delaySeconds * 1000;
        long jitter = randomJitter(jitterFraction);
        return baseMillis + jitter;
    }
}

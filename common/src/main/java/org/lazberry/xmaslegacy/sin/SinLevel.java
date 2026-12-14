package org.lazberry.xmaslegacy.sin;

import lombok.Getter;

import java.util.Arrays;

@Getter
public enum SinLevel {
    ANGEL(0, 10),
    LOW(11, 30),
    WARNING(31, 60),
    CRIMINAL(61, 80),
    FULLSTACK(81, 100);

    private final int minimum;
    private final int maximum;

    SinLevel(int minimum, int maximum) {
        this.minimum = minimum;
        this.maximum = maximum;
    }

    public static SinLevel getLevelByAmount(int amount) {
        if (amount < 0 || amount > 100)
            throw new IllegalArgumentException("invalid amount of point.");
        return Arrays.stream(values())
                .filter(v -> amount >= v.minimum)
                .filter(v -> amount <= v.maximum)
                .findFirst()
                .orElseThrow();
    }
}

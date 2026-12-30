package org.lazberry.xmaslegacy.temperature;

import lombok.AccessLevel;
import org.lazberry.xmaslegacy.balance.Balance;
import lombok.Getter;
import org.bukkit.Material;

import java.util.concurrent.TimeUnit;

@Getter
public enum WarmthLevel {
    WARM(2, 3, "&c&l뜨거운 온기", Material.MAGMA_BLOCK, 100_000),
    HIGH(1.5, 2, "&6&l따뜻한 온기", Material.CAMPFIRE, 50_000),
    AVERAGE(1, 1, "&e&l보통 온기", Material.LANTERN, 25_000),
    LOW(0.5, 0, "&f&l미지근한 온기", Material.TORCH, 10_000);

    /** One subscription lasts this long; buying again extends it. */
    public static final long SUBSCRIPTION_MILLIS = TimeUnit.DAYS.toMillis(7);

    private final double additionalRegeneration;
    private final int additionalWarmth;
    private final String displayName;
    private final Material icon;
    /** Per {@link #SUBSCRIPTION_MILLIS}. */
    @Getter(AccessLevel.NONE)
    private final Balance.Num price;

    WarmthLevel(double additionalRegeneration, int additionalWarmth, String displayName, Material icon, int price) {
        this.additionalRegeneration = additionalRegeneration;
        this.additionalWarmth = additionalWarmth;
        this.displayName = displayName;
        this.icon = icon;
        this.price = Balance.of("warmth-subscription." + name(), price);
    }

    public int getPrice() {
        return price.getAsInt();
    }
}

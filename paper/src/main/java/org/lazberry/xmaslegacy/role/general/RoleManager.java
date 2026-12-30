package org.lazberry.xmaslegacy.role.general;

import java.util.concurrent.ThreadLocalRandom;
import lombok.Data;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.ServerType;

@Components.Exclude(type = ServerType.LOBBY)
public class RoleManager {
    private final Farmer farmer = new Farmer();
    private final Miner miner = new Miner();
    private final Fisherman fisherman = new Fisherman();

    public Farmer farmer() { return farmer; }
    public Miner miner() { return miner; }
    public Fisherman fisherman() { return fisherman; }

    @Data
    public static class Farmer {
        private int additionalDropsMin = 1;
        private int additionalDropsMax = 3;
        private int additionalExpMin = 3;
        private int additionalExpMax = 5;
        private int plantingExp = 1;
        private double plantingExpChance = 0.3;
        private double bonusGrowthChance = 0.25;
        private double instantMaxGrowthChance = 0.03;
        private int bonusGrowthMin = 1;
        private int bonusGrowthMax = 2;

        /** How many growth steps a newly planted crop skips, out of {@code max}; mostly none. */
        public int rollBonusGrowth(int max) {
            var random = ThreadLocalRandom.current();
            if (random.nextDouble() >= bonusGrowthChance) return 0;
            if (random.nextDouble() < instantMaxGrowthChance) return max;
            return Math.min(max, random.nextInt(bonusGrowthMin, bonusGrowthMax + 1));
        }
    }

    @Data
    public static class Miner {
        private int expLowMin = 2;
        private int expLowMax = 5;
        private int expMediumMin = 5;
        private int expMediumMax = 10;
        private int expHighMin = 10;
        private int expHighMax = 18;
        private int expHighestMin = 20;
        private int expHighestMax = 35;
        private int expSpecialMin = 40;
        private int expSpecialMax = 60;
        private double searchChance = 0.4;
        private int searchRadius = 5;
        private int glowDuration = 20;
    }

    @Data
    public static class Fisherman {
        private int expCodMin = 5;
        private int expCodMax = 10;
        private int expSalmonMin = 10;
        private int expSalmonMax = 18;
        private int expPufferfishMin = 20;
        private int expPufferfishMax = 30;
        private int expTropicalFishMin = 35;
        private int expTropicalFishMax = 50;
        private int expJunkMin = 2;
        private int expJunkMax = 5;
        private int expTreasureMin = 40;
        private int expTreasureMax = 60;
        private double cookChance = 0.3;
        private int junkDollarMin = 1000;
        private int junkDollarMax = 2500;
        private int treasureDollarMin = 5000;
        private int treasureDollarMax = 15000;
    }
}
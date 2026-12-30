package org.lazberry.xmaslegacy.wild.frozen;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IceShardTest {
	@Test
	void isLongAndThinAndStaysWithinItsReach() {
		for (int seed = 0; seed < 200; seed++) {
			var random = new Random(seed);
			var shard = new IceShard(random, 2.2 + random.nextDouble(1.6), 30 + random.nextInt(15), random.nextDouble(0.35), 1 + random.nextInt(2));
			int reach = shard.reach(), low = reach, high = -reach, most = 0;
			for (int y = -reach; y <= reach; y++) {
				int layer = 0;
				for (int x = -reach; x <= reach; x++)
					for (int z = -reach; z <= reach; z++)
						if (shard.has(x, y, z)) {
							layer++;
							assertTrue(Math.max(Math.abs(x), Math.abs(z)) <= 16, "leaves the area a chunk may write to");
						}
				if (layer == 0) continue;
				low = Math.min(low, y);
				high = y;
				most = Math.max(most, layer);
			}
			assertTrue(high - low >= 24, "seed " + seed + " is " + (high - low) + " high");
			assertTrue(high - low >= 3 * Math.sqrt(most), "seed " + seed + " is not slender");
			assertFalse(shard.has(0, reach, 0) || shard.has(0, -reach, 0));
		}
	}
}

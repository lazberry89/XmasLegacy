package org.lazberry.xmaslegacy.wild.frozen;

import net.kyori.adventure.bossbar.BossBar;

import java.util.random.RandomGenerator;

/** The light of the frost swordsman's sword. Its colour is the skill that comes next, and it fills with every blow given and taken. */
final class SwordEnergy {
	enum Hue {
		RED("&c&l붉은 검기", BossBar.Color.RED), BLUE("&9&l푸른 검기", BossBar.Color.BLUE), GOLD("&6&l금빛 검기", BossBar.Color.YELLOW);

		final String title;
		final BossBar.Color bar;

		Hue(String title, BossBar.Color bar) {
			this.title = title;
			this.bar = bar;
		}
	}

	static final int FULL = 6, GIVEN = 2, TAKEN = 1;
	static final int TAKEN_EVERY = 10; // ticks, or four players would fill it in two seconds

	private final RandomGenerator random;
	private Hue hue;
	private int points, takenAt = -TAKEN_EVERY;

	SwordEnergy(RandomGenerator random) {
		this.random = random;
		hue = Hue.values()[random.nextInt(3)];
	}

	Hue hue() {
		return hue;
	}

	/** How bright it is: 1 as soon as the colour is chosen, 3 when it is full. */
	int level() {
		return isFull() ? 3 : points >= FULL / 2 ? 2 : 1;
	}

	boolean isFull() {
		return points >= FULL;
	}

	void given() {
		points = Math.min(FULL, points + GIVEN);
	}

	void taken(int now) {
		if (now - takenAt < TAKEN_EVERY) return;
		takenAt = now;
		points = Math.min(FULL, points + TAKEN);
	}

	void fill(Hue with) {
		hue = with;
		points = FULL;
	}

	/** Full at once, for a skill right after the last one: red only for somebody it can reach. */
	void link(boolean near) {
		if (hue == Hue.RED && !near) spend();
		points = FULL;
	}

	/** Used up. Never the same colour twice in a row. */
	void spend() {
		hue = Hue.values()[(hue.ordinal() + 1 + random.nextInt(2)) % 3];
		points = 0;
	}
}

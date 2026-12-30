package org.lazberry.xmaslegacy.wild.frozen;

import org.bukkit.util.Vector;

import java.util.Random;

/** The shape of one long, leaning splinter of ice around 0, 0, 0: flat uneven sides, needle ends, the lower one longer, and cracked through. */
final class IceShard {
	private static final int SIDES = 5;
	/** Every layer of blocks keeps at least this much around the axis, so a thin end does not fall apart into dots. */
	private static final double CORE = 0.75;

	private final double radius, up, down;
	private final Vector axis;
	private final Vector[] sides = new Vector[SIDES]; // pointing out; a longer one is a side closer to the axis
	private final Crack[] cracks;
	private final Vector[] chips;

	/** What lies beyond {@code at} along the axis broke off and slid by {@code slide}. */
	private record Crack(double at, double gap, Vector slant, Vector slide) {}

	IceShard(Random random, double radius, double length, double lean, int cracks) {
		this.radius = radius;
		this.up = length * random.nextDouble(0.3, 0.42);
		this.down = length - up;
		double angle = random.nextDouble(2 * Math.PI);
		this.axis = new Vector(Math.cos(angle) * Math.sin(lean), Math.cos(lean), Math.sin(angle) * Math.sin(lean));
		double turn = random.nextDouble(2 * Math.PI);
		for (int i = 0; i < SIDES; i++) {
			double at = turn + (i + random.nextDouble(-0.3, 0.3)) * 2 * Math.PI / SIDES;
			sides[i] = new Vector(Math.cos(at), 0, Math.sin(at)).multiply(1 / random.nextDouble(0.6, 1));
		}
		this.cracks = new Crack[cracks];
		for (int i = 0; i < cracks; i++) { // the first through the upper half, the next through the lower one
			double at = i % 2 == 0 ? up * random.nextDouble(0.15, 0.5) : -down * random.nextDouble(0.25, 0.6);
			this.cracks[i] = new Crack(at, random.nextDouble(1, 2.2), flat(random, 0.7), flat(random, 1.2));
		}
		this.chips = new Vector[cracks * 2];
		for (int i = 0; i < chips.length; i++) {
			double t = random.nextDouble(-down * 0.6, up * 0.6);
			chips[i] = axis.clone().multiply(t).add(flat(random, width(t)));
		}
	}

	private static Vector flat(Random random, double length) {
		double angle = random.nextDouble(2 * Math.PI);
		return new Vector(Math.cos(angle) * length, 0, Math.sin(angle) * length);
	}

	/** @return how far from 0, 0, 0 its blocks can be */
	int reach() {
		return (int) Math.ceil(Math.max(up, down) + 3);
	}

	private double width(double t) {
		return radius * (1 - Math.abs(t) / (t > 0 ? up : down));
	}

	boolean has(int x, int y, int z) {
		Vector at = new Vector(x, y, z);
		for (Vector chip : chips) if (at.distanceSquared(chip) < radius * radius * 0.2) return false;
		for (Crack crack : cracks) {
			double beyond = (at.dot(axis) + at.dot(crack.slant) - crack.at) * Math.signum(crack.at);
			if (beyond <= 0) continue;
			if (beyond < crack.gap) return false;
			at.subtract(crack.slide);
		}
		double t = at.dot(axis);
		if (t >= up || t <= -down) return false;
		Vector out = at.subtract(axis.clone().multiply(t));
		if (out.length() <= CORE) return true;
		double width = width(t);
		for (Vector side : sides) if (out.dot(side) > width) return false;
		return true;
	}
}

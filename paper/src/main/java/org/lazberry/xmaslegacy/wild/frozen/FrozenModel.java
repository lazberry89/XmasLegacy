package org.lazberry.xmaslegacy.wild.frozen;

import kr.toxicity.model.api.BetterModel;
import kr.toxicity.model.api.animation.AnimationIterator;
import kr.toxicity.model.api.animation.AnimationModifier;
import kr.toxicity.model.api.bukkit.platform.BukkitAdapter;
import kr.toxicity.model.api.tracker.DummyTracker;
import kr.toxicity.model.api.tracker.EntityTracker;
import kr.toxicity.model.api.tracker.ModelRotator;
import kr.toxicity.model.api.tracker.ModelScaler;
import kr.toxicity.model.api.tracker.Tracker;
import kr.toxicity.model.api.tracker.TrackerModifier;
import org.bukkit.Location;
import org.bukkit.entity.EnderCrystal;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/**
 * The BetterModel side of {@link FrozenFight}, kept apart so nothing here loads when that plugin is missing.
 * BetterModel plays idle and walk by itself; the models and the length of their animations come from design/mobs/frozen.
 */
final class FrozenModel {
	static final String BODY = "frozen_boss", ICE = "frozen_boss_ice", WARRIOR = "frozen_warrior", WRAITH = "frozen_wraith";
	static final String CIRCLE = "frozen_circle", ICICLE = "frozen_icicle", BEAM = "frozen_beam", WALL = "frozen_wall", CRYSTAL = "frost_crystal";
	static final String SWORDSMAN = "frost_swordsman", WAVE = "swordsman_wave", WAVE_FROST = "swordsman_wave_frost", GRAVE = "swordsman_grave", RING = "swordsman_ring", RING_FROST = "swordsman_ring_frost";
	private static final AnimationModifier ONCE = modifier(AnimationIterator.Type.PLAY_ONCE, 10);
	/** Never ends, so nothing may wait for its end: whoever plays it takes the model off. */
	private static final AnimationModifier HOLD = modifier(AnimationIterator.Type.HOLD_ON_LAST, 10);
	/** Under the single moves, above idle and walk, which have priority 0. */
	private static final AnimationModifier STANCE = modifier(AnimationIterator.Type.LOOP, 5);
	/** Over the single moves, which hide the lights it shows; it moves nothing else. */
	private static final AnimationModifier AURA = modifier(AnimationIterator.Type.LOOP, 20);
	private static final AnimationModifier REST = modifier(AnimationIterator.Type.LOOP, 0);
	/** Shown even when its middle is out of sight: the king and his circles are so wide that they would vanish at the edge of the screen. */
	private static final TrackerModifier LARGE = TrackerModifier.DEFAULT.toBuilder().sightTrace(false).build();
	private static final int SEEN_WITHIN = 80;

	private FrozenModel() {}

	private static AnimationModifier modifier(AnimationIterator.Type type, int priority) {
		return AnimationModifier.builder().priority(priority).type(type).build();
	}

	/**
	 * Puts the model on and starts with an animation, before the first packet: the finished body would flash up otherwise.
	 * BetterModel starts an animation called "spawn" anew at priority 0 for the first viewer, so one that has a stance under it needs another name.
	 */
	static void wear(Entity mob, String model, String first) {
		BetterModel.model(model).ifPresent(r -> r.getOrCreate(BukkitAdapter.adapt(mob), model.equals(WARRIOR) || model.equals(WRAITH) ? TrackerModifier.DEFAULT : LARGE, t -> {
			ownSize(t);
			t.animate(first, ONCE);
		}));
		PhoneModel.on(mob, model).play(first);
	}

	/** The mob's hitbox is a scaled zombie; the models are already drawn at full size. */
	private static void ownSize(EntityTracker tracker) {
		tracker.scaler(ModelScaler.defaultScaler());
	}

	/** Ice grows around an end crystal, which stays what is hit. It goes with the crystal. */
	static void encase(EnderCrystal crystal) {
		if (tracker(crystal, CRYSTAL) == null) wear(crystal, CRYSTAL, "grow");
	}

	static void play(Entity mob, String model, String animation) {
		var tracker = tracker(mob, model);
		if (tracker != null) tracker.task(() -> tracker.animate(animation, ONCE));
		var phone = PhoneModel.of(mob, model);
		if (phone != null) phone.play(animation);
	}

	/** A stance goes on under the single moves until {@link #endStance}. */
	static void stance(Entity mob, String model, String animation) {
		var tracker = tracker(mob, model);
		if (tracker != null) tracker.task(() -> tracker.animate(animation, STANCE));
		var phone = PhoneModel.of(mob, model);
		if (phone != null) phone.stance(animation);
	}

	/** Goes on over everything until {@link #endStance}. Phones play one animation at a time and do not see it. */
	static void aura(Entity mob, String model, String animation) {
		var tracker = tracker(mob, model);
		if (tracker != null) tracker.task(() -> tracker.animate(animation, AURA));
	}

	/** All three on the thread of the tracker: stopping sends packets, and from ours that breaks when both send at once. */
	static void endStance(Entity mob, String model, String animation) {
		var tracker = tracker(mob, model);
		if (tracker != null) tracker.task(() -> tracker.stopAnimation(animation));
		var phone = PhoneModel.of(mob, model);
		if (phone != null) phone.endStance(animation);
	}

	/** The king's body is thrown off while the ice, worn on the same spot, comes out of it. */
	static void change(Entity mob) {
		var body = tracker(mob, BODY);
		if (body != null) body.animate("shed", HOLD);
		var phone = PhoneModel.of(mob, BODY);
		if (phone != null) phone.hold("shed");
		wear(mob, ICE, "emerge");
	}

	static void takeOff(Entity mob, String model) {
		var tracker = tracker(mob, model);
		if (tracker != null) tracker.close();
		var phone = PhoneModel.of(mob, model);
		if (phone != null) phone.close();
	}

	/** The death outlasts the dead mob, so a model without a mob plays it. */
	static void die(LivingEntity mob, String model) {
		fall(mob, model, "death");
	}

	/** Arms of bone come out of a circle and pull the swordsman under; his blade stays until the end of the animation. */
	static void drag(LivingEntity mob) {
		once(fall(mob, SWORDSMAN, "death"), GRAVE, "drag", 1);
	}

	/** The king's armour breaks off and nothing comes out of it. */
	static void crumble(LivingEntity mob) {
		fall(mob, BODY, "shed");
	}

	private static Location fall(LivingEntity mob, String model, String animation) {
		mob.setVisibleByDefault(false); // invisible is not enough: a glowing body keeps its outline, and every body leaves smoke
		takeOff(mob, model);
		Location at = mob.getLocation();
		at.setYaw(mob.getBodyYaw());
		at.setPitch(0);
		once(at, model, animation, 1);
		return at;
	}

	/** Plays one animation there and is gone. */
	static void once(Location at, String model, String animation, float size) {
		var tracker = put(at, model, size);
		if (tracker == null) return;
		tracker.animate(animation, ONCE, tracker::close);
		show(tracker, at);
		PhoneModel.at(at, model, size, SEEN_WITHIN).playLast(animation);
	}

	/** A circle opens and turns there. @return what closes it */
	static Runnable circle(Location at, float size) {
		var tracker = put(at, CIRCLE, size);
		if (tracker == null) return () -> {};
		tracker.animate("open", ONCE);
		show(tracker, at);
		var phone = PhoneModel.at(at, CIRCLE, size, SEEN_WITHIN).play("open");
		return () -> {
			tracker.animate("close", ONCE, tracker::close);
			phone.playLast("close");
		};
	}

	/** Four blocks of the beam, from there to where the location looks. */
	static Piece beam(Location at) {
		return piece(at, BEAM, null);
	}

	/** The crescent of the swordsman, rolled as he cuts for the first, second or third. */
	static Piece wave(Location at, boolean frost, int cut) {
		return piece(at, frost ? WAVE_FROST : WAVE, "fly_" + cut);
	}

	private static Piece piece(Location at, String model, @Nullable String animation) {
		var tracker = put(at, model, 1);
		if (tracker != null) {
			tracker.rotator(ModelRotator.DEFAULT); // without it only the yaw arrives, and the beam lies flat
			if (animation != null) tracker.animate(animation, REST);
			show(tracker, at);
		}
		var where = new AtomicReference<@Nullable Location>(at.clone());
		new PhoneModel(model, 1, SEEN_WITHIN, null, where::get).stance(animation);
		return new Piece(tracker, where);
	}

	record Piece(@Nullable DummyTracker tracker, AtomicReference<@Nullable Location> at) {
		void set(Location to) {
			if (tracker != null) tracker.location(BukkitAdapter.adapt(to));
			at.set(to.clone());
		}

		void close() {
			if (tracker != null) tracker.close();
			at.set(null);
		}
	}

	/** The ring of the seal in six equal pieces, rising out of the ground; nobody sees it before {@link Wall#show}. */
	static Wall wall(Location home, double radius) {
		List<DummyTracker> pieces = new ArrayList<>();
		List<PhoneModel> phones = new ArrayList<>();
		for (int i = 0; i < 6; i++) {
			Location at = home.clone();
			at.setYaw(i * 60);
			at.setPitch(0);
			var tracker = put(at.subtract(at.getDirection().multiply(radius)), WALL, 1); // its front looks at the middle
			if (tracker == null) continue;
			tracker.animate("rise", ONCE);
			pieces.add(tracker);
			phones.add(PhoneModel.at(at, WALL, 1, SEEN_WITHIN).play("rise"));
		}
		return new Wall(pieces, phones);
	}

	record Wall(List<DummyTracker> pieces, List<PhoneModel> phones) {
		void show(Player p, boolean seen) {
			var player = BukkitAdapter.adapt(p);
			for (DummyTracker piece : pieces) {
				if (piece.isSpawned(player) == seen) continue;
				if (seen) piece.spawn(player);
				else piece.remove(player);
			}
		}

		void fall() {
			pieces.forEach(t -> t.animate("fall", HOLD));
			phones.forEach(p -> p.hold("fall"));
		}

		void close() {
			pieces.forEach(DummyTracker::close);
			phones.forEach(PhoneModel::close);
		}
	}

	private static @Nullable DummyTracker put(Location at, String model, float size) {
		return BetterModel.model(model).map(r -> {
			var tracker = r.create(BukkitAdapter.adapt(at), LARGE);
			tracker.scaler(ModelScaler.value(size));
			tracker.animate("idle", REST); // only a model on a mob does this by itself
			return tracker;
		}).orElse(null);
	}

	private static void show(DummyTracker tracker, Location at) {
		at.getNearbyPlayers(SEEN_WITHIN).forEach(p -> tracker.spawn(BukkitAdapter.adapt(p)));
	}

	private static @Nullable Tracker tracker(Entity mob, String model) {
		var registry = BetterModel.registryOrNull(mob.getUniqueId());
		return registry == null ? null : registry.tracker(model);
	}
}

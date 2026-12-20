package org.lazberry.xmaslegacy.wild.frozen;

import kr.toxicity.model.api.BetterModel;
import kr.toxicity.model.api.animation.AnimationIterator;
import kr.toxicity.model.api.animation.AnimationModifier;
import kr.toxicity.model.api.bukkit.platform.BukkitAdapter;
import kr.toxicity.model.api.tracker.EntityTracker;
import kr.toxicity.model.api.tracker.ModelScaler;
import kr.toxicity.model.api.tracker.Tracker;
import kr.toxicity.model.api.tracker.TrackerModifier;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

/**
 * The BetterModel side of {@link FrozenMob}, kept apart so nothing here loads when that plugin is missing.
 * BetterModel plays idle and walk by itself; the models and the length of their animations come from design/mobs/frozen.
 */
final class FrozenModel {
	static final String BODY = "frozen";
	static final String ICE = "frozen_ice";
	private static final AnimationModifier ONCE = modifier(AnimationIterator.Type.PLAY_ONCE);
	private static final AnimationModifier HOLD = modifier(AnimationIterator.Type.HOLD_ON_LAST);

	private FrozenModel() {}

	/** Above idle and walk, which have priority 0. */
	private static AnimationModifier modifier(AnimationIterator.Type type) {
		return AnimationModifier.builder().priority(10).type(type).build();
	}

	static void wear(Entity mob, String model) {
		BetterModel.model(model).ifPresent(r -> r.getOrCreate(BukkitAdapter.adapt(mob), TrackerModifier.DEFAULT, FrozenModel::ownSize));
	}

	/** The mob's hitbox is a scaled zombie; the models are already drawn at full size. */
	private static void ownSize(EntityTracker tracker) {
		tracker.scaler(ModelScaler.defaultScaler());
	}

	static void attack(Entity mob, String model) {
		var tracker = tracker(mob, model);
		if (tracker != null) tracker.animate("attack", ONCE);
	}

	/** The rotten body sheds its skin while the ice body, worn on the same spot, comes out of it. */
	static void change(Entity mob) {
		var body = tracker(mob, BODY);
		if (body != null) body.animate("shed", HOLD);
		BetterModel.model(ICE).ifPresent(r -> r.getOrCreate(BukkitAdapter.adapt(mob), TrackerModifier.DEFAULT, t -> {
			ownSize(t);
			t.animate("emerge", ONCE); // before the first packet, or the finished ice body flashes up
		}));
	}

	static void takeOff(Entity mob, String model) {
		var tracker = tracker(mob, model);
		if (tracker != null) tracker.close();
	}

	/** The death outlasts the dead mob, so a model without a mob plays it. */
	static void crumble(LivingEntity mob) {
		takeOff(mob, ICE);
		Location at = mob.getLocation();
		at.setYaw(mob.getBodyYaw());
		at.setPitch(0);
		BetterModel.model(ICE).ifPresent(r -> {
			var tracker = r.create(BukkitAdapter.adapt(at));
			tracker.animate("death", ONCE, tracker::close);
			at.getNearbyPlayers(64).forEach(p -> tracker.spawn(BukkitAdapter.adapt(p)));
		});
	}

	/** A Frozen without a mob, for one player. @return what takes it away */
	static Runnable show(Player player, Location at) {
		return BetterModel.model(BODY).<Runnable>map(r -> {
			var tracker = r.create(BukkitAdapter.adapt(at));
			tracker.animate("idle");
			tracker.spawn(BukkitAdapter.adapt(player));
			return tracker::close;
		}).orElse(() -> {});
	}

	private static Tracker tracker(Entity mob, String model) {
		var registry = BetterModel.registryOrNull(mob.getUniqueId());
		return registry == null ? null : registry.tracker(model);
	}
}

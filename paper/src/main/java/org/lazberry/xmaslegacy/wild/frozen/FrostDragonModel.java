package org.lazberry.xmaslegacy.wild.frozen;

import kr.toxicity.model.api.BetterModel;
import kr.toxicity.model.api.animation.AnimationIterator;
import kr.toxicity.model.api.animation.AnimationModifier;
import kr.toxicity.model.api.bukkit.platform.BukkitAdapter;
import kr.toxicity.model.api.nms.HitBoxListener;
import kr.toxicity.model.api.tracker.EntityTracker;
import kr.toxicity.model.api.tracker.ModelRotation;
import kr.toxicity.model.api.tracker.ModelRotator;
import kr.toxicity.model.api.tracker.ModelScaler;
import kr.toxicity.model.api.tracker.TrackerModifier;
import kr.toxicity.model.api.tracker.TrackerUpdateAction;
import kr.toxicity.model.api.util.function.BonePredicate;
import org.bukkit.Location;
import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.ItemDisplay;

/** What players see and hit of the frost dragon. An empty display carries it, and its hit_ bones hand every blow on to the real dragon, which nobody sees. */
final class FrostDragonModel {
	static final String NAME = "frost_dragon", DUST = "frost_dragon_dust";
	private static final float SIZE = 3.5f;
	private static final int BLEND = 3; // ticks, as long as the carrier takes to its next place: land and takeoff hand over 8.75 blocks between the two
	private static final TrackerModifier FAR = TrackerModifier.DEFAULT.toBuilder().sightTrace(false).build();
	private static final AnimationModifier MOVE = modifier(AnimationIterator.Type.PLAY_ONCE, 10), LAST = modifier(AnimationIterator.Type.HOLD_ON_LAST, 20);
	private static final AnimationModifier STANCE = modifier(AnimationIterator.Type.LOOP, 5);

	private final ItemDisplay carrier;
	private final EntityTracker tracker;
	private final PhoneModel phone;
	private volatile float yaw, pitch; // read by the threads of BetterModel
	private String stance = "", move = "";

	FrostDragonModel(EnderDragon dragon, Location at, String first) {
		yaw = at.getYaw();
		carrier = at.getWorld().spawn(flat(at), ItemDisplay.class, d -> {
			d.setTeleportDuration(BLEND);
			d.setPersistent(false);
		});
		tracker = BetterModel.model(NAME).orElseThrow().getOrCreate(BukkitAdapter.adapt(carrier), FAR, t -> {
			t.scaler(ModelScaler.value(SIZE));
			t.rotator(ModelRotator.DEFAULT);
			t.rotation(() -> new ModelRotation(pitch, yaw));
			t.update(TrackerUpdateAction.viewRange(4), BonePredicate.TRUE);
		});
		tracker.createHitBox(BetterModel.nms().adapt(BukkitAdapter.adapt(dragon)), HitBoxListener.builder().build(), BonePredicate.from(b -> b.name().name().startsWith("hit_")));
		stance = first;
		tracker.animate(first, STANCE);
		phone = new PhoneModel(NAME, SIZE, 200, null, () -> {
			if (!carrier.isValid()) return null;
			Location now = carrier.getLocation();
			now.setYaw(yaw);
			now.setPitch(pitch);
			return now;
		});
		phone.stance(first);
	}

	private static AnimationModifier modifier(AnimationIterator.Type type, int priority) {
		return AnimationModifier.builder().start(BLEND).priority(priority).type(type).build();
	}

	static boolean exists() {
		return BetterModel.model(NAME).isPresent();
	}

	private static Location flat(Location at) {
		Location flat = at.clone();
		flat.setYaw(0);
		flat.setPitch(0);
		return flat;
	}

	boolean isValid() {
		return carrier.isValid() && !tracker.isClosed();
	}

	void move(Location at) {
		yaw = at.getYaw();
		pitch = at.getPitch();
		carrier.teleport(flat(at));
	}

	/** Goes on under the single moves until the next one. Stopped on the thread of the tracker, as in {@link FrozenModel#endStance}. */
	void stance(String animation) {
		if (stance.equals(animation)) return;
		String before = stance;
		stance = animation;
		phone.stance(animation);
		tracker.task(() -> {
			tracker.animate(animation, STANCE);
			tracker.stopAnimation(before);
		});
	}

	void play(String animation) {
		String before = move;
		move = animation;
		phone.play(animation);
		tracker.task(() -> {
			if (!before.isEmpty()) tracker.stopAnimation(before);
			tracker.animate(animation, MOVE);
		});
	}

	void die() {
		tracker.task(() -> tracker.animate("death", LAST));
		phone.hold("death");
	}

	/** The pieces of the dead dragon in the place it lies in, taken by the wind one after another. */
	static void scatter(Location at) {
		BetterModel.model(DUST).ifPresent(r -> {
			var dust = r.create(BukkitAdapter.adapt(at), FAR);
			dust.scaler(ModelScaler.value(SIZE));
			dust.update(TrackerUpdateAction.viewRange(4), BonePredicate.TRUE);
			dust.animate("scatter", AnimationModifier.builder().priority(10).type(AnimationIterator.Type.PLAY_ONCE).build(), dust::close);
			at.getNearbyPlayers(160).forEach(p -> dust.spawn(BukkitAdapter.adapt(p)));
			PhoneModel.at(at, DUST, SIZE, 160).playLast("scatter");
		});
	}

	void close() {
		tracker.close();
		phone.close();
		carrier.remove();
	}
}

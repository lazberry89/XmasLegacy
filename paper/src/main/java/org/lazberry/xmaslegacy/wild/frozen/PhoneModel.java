package org.lazberry.xmaslegacy.wild.frozen;

import kr.toxicity.model.api.BetterModel;
import kr.toxicity.model.api.data.blueprint.BlueprintAnimation;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.XmasLegacy;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * The same model for phones, which cannot show the displays BetterModel builds a mob of. The extension XmasModels in the Geyser of the proxy
 * (XmasResourcePack/bedrock/extension) puts it up as an entity of its own; a player behind it listens on {@link #CHANNEL}, nobody else does.
 */
final class PhoneModel {
	static final String CHANNEL = "xmas:model";
	private static final int ADD = 0, MOVE = 1, PLAY = 2, REMOVE = 3;
	private static final List<PhoneModel> ALL = new ArrayList<>();
	private static @Nullable BukkitTask task;
	private static int next;

	private final int id = next++;
	private final String model;
	private final float scale;
	private final int range;
	private final Supplier<@Nullable Location> where;
	private final @Nullable UUID mob;
	private final Map<String, BlueprintAnimation> animations;
	private final List<String> names;
	private final Set<UUID> viewers = new HashSet<>();
	private @Nullable Location at;
	private @Nullable String stance, move;
	private int left, still, variant; // ticks the move goes on, ticks it has stood, what is played
	private boolean again, last;

	/** @param where it stands now, or null once it is gone */
	PhoneModel(String model, float scale, int range, @Nullable UUID mob, Supplier<@Nullable Location> where) {
		this.model = model;
		this.scale = scale;
		this.range = range;
		this.mob = mob;
		this.where = where;
		animations = BetterModel.model(model).map(r -> r.animations()).orElse(Map.of());
		names = animations.keySet().stream().sorted().toList(); // as mobs.py counts them
		ALL.add(this);
		if (task == null) {
			var plugin = XmasLegacy.getInstance();
			Bukkit.getMessenger().registerOutgoingPluginChannel(plugin, CHANNEL);
			task = Bukkit.getScheduler().runTaskTimer(plugin, PhoneModel::tickAll, 1, 1);
		}
	}

	static PhoneModel on(Entity mob, String model) {
		return new PhoneModel(model, 1, 80, mob.getUniqueId(), () -> {
			if (!mob.isValid()) return null;
			Location at = mob.getLocation();
			if (mob instanceof org.bukkit.entity.LivingEntity l) at.setYaw(l.getBodyYaw());
			at.setPitch(0);
			return at;
		});
	}

	static PhoneModel at(Location at, String model, float scale, int range) {
		Location there = at.clone();
		return new PhoneModel(model, scale, range, null, () -> there);
	}

	static @Nullable PhoneModel of(Entity mob, String model) {
		for (PhoneModel m : ALL) if (mob.getUniqueId().equals(m.mob) && m.model.equals(model)) return m;
		return null;
	}

	/** Once, over the stance. */
	PhoneModel play(String animation) {
		var a = animations.get(animation);
		if (a == null) return this;
		move = animation;
		left = Math.max(1, Math.round(a.length() * 20));
		last = false;
		again = !again;
		return this;
	}

	/** Plays it, and is gone with its end. */
	void playLast(String animation) {
		play(animation);
		last = true;
	}

	/** Plays it and stays in its last pose. */
	void hold(String animation) {
		play(animation);
		left = Integer.MAX_VALUE;
	}

	void stance(@Nullable String animation) {
		stance = animation;
	}

	void endStance(String animation) {
		if (animation.equals(stance)) stance = null;
		if (animation.equals(move)) move = null;
	}

	void close() {
		if (!ALL.remove(this)) return;
		for (UUID v : viewers) {
			Player p = Bukkit.getPlayer(v);
			if (p != null) send(p, REMOVE);
		}
		viewers.clear();
	}

	// --- every tick ----------------------------------------------------------------------------------------------------------------------------------

	private static void tickAll() {
		List<Player> phones = new ArrayList<>();
		for (Player p : Bukkit.getOnlinePlayers()) if (!p.isDead() && p.getListeningPluginChannels().contains(CHANNEL)) phones.add(p);
		for (PhoneModel m : List.copyOf(ALL)) m.tick(phones);
		if (ALL.isEmpty() && task != null) {
			task.cancel();
			task = null;
		}
	}

	private void tick(List<Player> phones) {
		Location now = where.get();
		if (now == null || move != null && left-- <= 0 && last) {
			close();
			return;
		}
		if (move != null && left < 0) move = null;
		boolean moved = at == null || !at.equals(now);
		still = at != null && at.getWorld() == now.getWorld() && Math.hypot(at.getX() - now.getX(), at.getZ() - now.getZ()) > 0.01 ? 0 : still + 1;
		at = now.clone();
		int before = variant;
		variant = variant();
		Set<UUID> here = new HashSet<>();
		for (Player p : phones) {
			if (p.getWorld() != at.getWorld() || p.getLocation().distanceSquared(at) > (double) range * range) continue;
			here.add(p.getUniqueId());
			if (viewers.add(p.getUniqueId())) {
				send(p, ADD);
				continue;
			}
			if (moved) send(p, MOVE);
			if (variant != before) send(p, PLAY);
		}
		viewers.removeIf(v -> {
			if (here.contains(v)) return false;
			Player p = Bukkit.getPlayer(v);
			if (p != null) send(p, REMOVE);
			return true;
		});
	}

	/** Twice the place of the animation, and one more every other time, so that the same one starts anew. */
	private int variant() {
		String base = stance != null ? stance : still < 4 && names.contains("walk") ? "walk" : "idle";
		int place = Math.max(0, names.indexOf(move != null ? move : base));
		return place * 2 + (move != null && again ? 1 : 0);
	}

	private void send(Player p, int what) {
		var bytes = new ByteArrayOutputStream();
		try (var out = new DataOutputStream(bytes)) {
			out.writeByte(what);
			out.writeInt(id);
			if (what == ADD) {
				out.writeUTF(model);
				out.writeFloat(scale);
				out.writeInt(variant);
			}
			if (what == ADD || what == MOVE) for (double v : new double[]{at.getX(), at.getY(), at.getZ(), at.getYaw(), at.getPitch()}) out.writeFloat((float) v);
			if (what == PLAY) out.writeInt(variant);
		} catch (IOException e) {
			throw new IllegalStateException(e); // memory does not fail
		}
		p.sendPluginMessage(XmasLegacy.getInstance(), CHANNEL, bytes.toByteArray());
	}
}

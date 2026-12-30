package org.lazberry.xmaslegacy.wild.frozen;

import org.lazberry.xmaslegacy.balance.Balance;
import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Task;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.plugin.Tasks;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** The only thing that comes by itself in the frozen mist, by day and by night. The biome's own spawn list is empty, so this looks for places itself. */
@Task
@Components.Include(type = {ServerType.MAIN, ServerType.WILD})
public class FrozenWraiths implements Tasks {
	/** About one every 30 seconds for each player: with the shard's chance a heart takes one player about 10 minutes. */
	private static final int EVERY = 100, ONE_IN = 6;
	private static final int MOST = 3, COUNTED_WITHIN = 64;
	private static final int NEAREST = 26, FARTHEST = 42;
	static final int EXP = 8, WARMTH = 5;
	private static final double PER_LOOTING = 0.05; // added to the shard's chance for each level
	private static final int HEART_LANDS = 22; // ticks into the death

	private final FrozenBoss boss;
	private final List<FrozenWraith> all = new ArrayList<>();
	private @Nullable XmasLegacy plugin;
	private @Nullable BukkitTask task;
	private int age;

	@Inject
	public FrozenWraiths(FrozenBoss boss) {
		this.boss = boss;
	}

	@Override
	public void startTask(@NotNull XmasLegacy plugin) {
		if (task != null) return;
		this.plugin = plugin;
		task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 1, 1);
	}

	@Override
	public void stopTask() {
		if (task == null) return;
		task.cancel();
		task = null;
		all.forEach(w -> w.mob.remove());
		all.clear();
	}

	private void tick() {
		all.removeIf(w -> !w.tick());
		if (++age % EVERY == 0)
			for (Player p : Bukkit.getOnlinePlayers()) if (ThreadLocalRandom.current().nextInt(ONE_IN) == 0) spawnNear(p);
	}

	private void spawnNear(Player player) {
		Location from = player.getLocation();
		if (!FrozenSeal.stands(player) || !FrozenMist.isAt(from) || isUnwelcome(from)) return;
		if (all.stream().filter(w -> w.mob.getWorld() == from.getWorld() && w.mob.getLocation().distanceSquared(from) < COUNTED_WITHIN * COUNTED_WITHIN).count() >= MOST) return;
		var random = ThreadLocalRandom.current();
		Location spot = null; // water and ice take up to 40% of the ground
		for (int i = 0; i < 5 && spot == null; i++) spot = FrozenGround.spot(from, random.nextDouble(2 * Math.PI), random.nextDouble(NEAREST, FARTHEST));
		if (spot != null && !isUnwelcome(spot)) spawn(spot);
	}

	@Nullable FrozenWraith spawn(@NotNull Location at) {
		FrozenWraith wraith = FrozenWraith.rise(this, at);
		if (wraith != null) all.add(wraith);
		return wraith;
	}

	/** Not where Frozen fights: whoever is sealed in with him has enough to do. */
	boolean isUnwelcome(Location at) {
		return at.getWorld().getDifficulty() == Difficulty.PEACEFUL || boss.isFighting(at);
	}

	void chill(Player player, int amount) {
		boss.chill(player, amount);
	}

	@Nullable FrozenWraith of(@NotNull Entity entity) {
		for (FrozenWraith w : all) if (w.mob.equals(entity)) return w;
		return null;
	}

	static double shardChance(int looting) {
		return Balance.WRAITH_SHARD.getAsDouble() + looting * PER_LOOTING;
	}

	/** Its heart falls out: warmth for whoever killed it, and now and then a piece to keep. */
	void died(@NotNull FrozenWraith wraith) {
		all.remove(wraith);
		wraith.die();
		Player by = wraith.mob.getKiller();
		if (by == null) return;
		boss.warm(by, WARMTH);
		if (plugin == null || ThreadLocalRandom.current().nextDouble() >= shardChance(by.getInventory().getItemInMainHand().getEnchantmentLevel(Enchantment.LOOTING))) return;
		Location at = wraith.mob.getLocation().add(0, 0.3, 0);
		Bukkit.getScheduler().runTaskLater(plugin, () -> {
			at.getWorld().dropItem(at, FrozenHeart.shard(1));
			at.getWorld().spawnParticle(Particle.END_ROD, at, 15, 0.2, 0.2, 0.2, 0.05);
			FrozenFight.sound(at, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 2, 0.8f);
		}, HEART_LANDS);
	}
}

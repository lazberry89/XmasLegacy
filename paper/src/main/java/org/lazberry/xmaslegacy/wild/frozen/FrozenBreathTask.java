package org.lazberry.xmaslegacy.wild.frozen;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Task;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.plugin.Tasks;
import org.lazberry.xmaslegacy.user.UserManager;

import java.util.ArrayList;

/** Breath that shows in the cold of the frozen mist, faster the colder the player is. */
@Task
@Components.Include(type = {ServerType.MAIN, ServerType.WILD})
public class FrozenBreathTask implements Tasks {
	private static final int EVERY = 20;

	private final UserManager um;
	private @Nullable BukkitTask task;
	private int seconds;

	@Inject
	public FrozenBreathTask(UserManager um) {
		this.um = um;
	}

	@Override
	public void startTask(@NotNull XmasLegacy plugin) {
		if (task == null) task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
			seconds++;
			Bukkit.getOnlinePlayers().forEach(this::breathe);
		}, EVERY, EVERY);
	}

	@Override
	public void stopTask() {
		if (task == null) return;
		task.cancel();
		task = null;
	}

	private void breathe(Player player) {
		var user = um.getUser(player.getUniqueId());
		if (user == null || (seconds + player.getEntityId()) % secondsBetween(user.getIcingState()) != 0) return; // the id keeps a group out of step
		if (player.isDead() || player.isInvisible() || player.isUnderWater() || player.getGameMode() == GameMode.SPECTATOR) return;
		if (!FrozenMist.isAt(player.getLocation())) return;
		Location mouth = player.getEyeLocation();
		var ahead = mouth.getDirection();
		mouth.add(ahead.clone().multiply(0.45)).subtract(0, 0.2, 0);
		var seenBy = new ArrayList<>(player.getTrackedBy()); // not who merely stands near: a hidden admin must not be given away
		seenBy.add(player);
		for (int i = 0; i < 4; i++) // count 0: the offset is the direction it drifts in
			player.getWorld().spawnParticle(Particle.WHITE_SMOKE, seenBy, player, mouth.getX(), mouth.getY(), mouth.getZ(), 0,
					ahead.getX(), ahead.getY(), ahead.getZ(), 0.02 + 0.015 * i, null, false);
	}

	/** From every 5 seconds when warm (100) to every second when frozen (0). */
	static int secondsBetween(int icingState) {
		return 1 + icingState / 25;
	}
}

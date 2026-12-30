package org.lazberry.xmaslegacy.wild.frozen;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Task;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.plugin.Tasks;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** A scream from somewhere in the frozen mist now and then. A biome has room for one such sound, and the wind has it. */
@Task
@Components.Include(type = {ServerType.MAIN, ServerType.WILD})
public class FrozenScreamTask implements Tasks {
	/** Each player in the mist hears one about every 100 seconds, never sooner than 20 after the last. */
	private static final int EVERY = 400, ONE_IN = 5;
	private static final int NEAREST = 20, FARTHEST = 40;
	private static final float VOLUME = 3; // carries 48 blocks, so it is faint at the far end
	private static final List<Sound> SCREAMS = List.of(Sound.ENTITY_FOX_SCREECH, Sound.ENTITY_GHAST_SCREAM, Sound.ENTITY_GOAT_SCREAMING_DEATH);

	private @Nullable BukkitTask task;

	@Override
	public void startTask(@NotNull XmasLegacy plugin) {
		if (task == null) task = Bukkit.getScheduler().runTaskTimer(plugin, () -> Bukkit.getOnlinePlayers().forEach(FrozenScreamTask::maybeScream), EVERY, EVERY);
	}

	@Override
	public void stopTask() {
		if (task == null) return;
		task.cancel();
		task = null;
	}

	private static void maybeScream(Player player) {
		var random = ThreadLocalRandom.current();
		Location from = player.getLocation();
		if (random.nextInt(ONE_IN) != 0 || !FrozenMist.isAt(from)) return;
		double angle = random.nextDouble(2 * Math.PI), distance = random.nextDouble(NEAREST, FARTHEST);
		player.playSound(from.add(Math.cos(angle) * distance, 0, Math.sin(angle) * distance), SCREAMS.get(random.nextInt(SCREAMS.size())),
				SoundCategory.AMBIENT, VOLUME, random.nextFloat(0.5f, 0.7f)); // low and slow, so the animal is not recognised
	}
}

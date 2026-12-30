package org.lazberry.xmaslegacy.wild.frozen;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Entity;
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

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Makes the dragon of every End the frost dragon while somebody is near. Without BetterModel or its model the vanilla dragon stays as it is. */
@Task
@Components.Include(type = {ServerType.MAIN, ServerType.WILD})
public class FrostDragon implements Tasks {
	private static final int LOOK_EVERY = 20;

	private final FrozenBoss frozen;
	private final Map<World, FrostDragonFight> fights = new HashMap<>();
	private @Nullable BukkitTask task;
	private int age;

	@Inject
	public FrostDragon(FrozenBoss frozen) {
		this.frozen = frozen;
	}

	@Override
	public void startTask(@NotNull XmasLegacy plugin) {
		if (task == null) task = Bukkit.getScheduler().runTaskTimer(plugin, () -> tick(plugin), 1, 1);
	}

	@Override
	public void stopTask() {
		if (task == null) return;
		task.cancel();
		task = null;
		fights.values().forEach(FrostDragonFight::end);
		fights.clear();
	}

	private void tick(XmasLegacy plugin) {
		for (World world : List.copyOf(fights.keySet())) if (!fights.get(world).tick()) fights.remove(world);
		if (++age % LOOK_EVERY != 0 || !FrozenBoss.modelled() || !FrostDragonModel.exists()) return;
		for (World world : Bukkit.getWorlds()) {
			var battle = world.getEnderDragonBattle();
			if (battle == null || fights.containsKey(world) || world.getPlayers().stream().noneMatch(FrostDragonFight::isNear)) continue;
			var dragon = battle.getEnderDragon();
			if (dragon != null && dragon.isValid() && !dragon.isDead()) fights.put(world, new FrostDragonFight(plugin, frozen, battle, dragon));
		}
	}

	@Nullable FrostDragonFight fightOf(@NotNull Entity entity) {
		FrostDragonFight fight = fights.get(entity.getWorld());
		return fight != null && fight.isDragon(entity) ? fight : null;
	}

	/** Whether its cold takes this player's warmth, as the frozen mist does. */
	public boolean chills(@NotNull Player player) {
		FrostDragonFight fight = fights.get(player.getWorld());
		return fight != null && fight.isCold() && FrostDragonFight.isNear(player);
	}

	/** Whether its last snowstorm blows on this player. */
	public boolean storms(@NotNull Player player) {
		return chills(player) && fights.get(player.getWorld()).isRaging();
	}
}

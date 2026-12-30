package org.lazberry.xmaslegacy.icing;

import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.user.UserManager;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Task;
import org.lazberry.xmaslegacy.plugin.Tasks;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.wild.frozen.FrozenMist;
import org.lazberry.xmaslegacy.wild.frozen.FrostDragon;
import org.lazberry.xmaslegacy.wild.frozen.FrozenStormTask;

@Slf4j
@Task
@Components.Include(type = {ServerType.MAIN, ServerType.WILD})
public class IcingSystem implements Tasks {
	private static final int FULL = 100, RECOVERY = 5, LOSS = 1, STORM_LOSS = 2;

	private final @NotNull IcingBossBarManager bar;
	private final @NotNull UserManager um;
	private final @NotNull FrozenStormTask storm;
	private final @NotNull FrostDragon dragons;
    private @Nullable BukkitTask task;

	@Inject
    public IcingSystem(@NotNull IcingBossBarManager bar, @NotNull UserManager um, @NotNull FrozenStormTask storm, @NotNull FrostDragon dragons) {
		this.bar = bar;
		this.um = um;
		this.storm = storm;
		this.dragons = dragons;
    }

	/**
	 * This scheduler reduces player's icing state inside the frozen mist and near the frost dragon, and gives it back outside.
	 * Built not to be stopped, check if stopped.
	 * @param plugin Plugin instance.
	 */
	@Override
    public void startTask(@NotNull XmasLegacy plugin) {
        if (this.task != null) return;
		log.warn("Basic Icing Scheduler started.");
        this.task = Bukkit.getScheduler().runTaskTimer(plugin, () ->
            Bukkit.getOnlinePlayers().forEach(p -> {
                if (p.isInvulnerable()
		                || p.getGameMode() == GameMode.CREATIVE
		                || p.getGameMode() == GameMode.SPECTATOR) return;
                var uuid = p.getUniqueId();
                var user = um.getUser(uuid);
                if (user == null || user.isImmuneToIcing()) {
                    bar.removeBar(p);
                    return;
                }

                int amount = user.getIcingState();
				boolean inMist = FrozenMist.isAt(p.getLocation()) || dragons.chills(p);
				int nextAmount = nextState(amount, inMist, storm.hits(p) || dragons.storms(p));
				if (!inMist) {
					user.setIcingState(nextAmount);
					if (nextAmount == FULL) bar.removeBar(p);
					else bar.updateBar(p, nextAmount);
					return;
				}
				var event = new PlayerIcingStateReduceEvent(p, user, amount, nextAmount);
				Bukkit.getPluginManager().callEvent(event);

				if (event.isCancelled()) return;
				var resetAmount = event.getNextAmount();
                user.setIcingState(resetAmount);

                bar.updateBar(p, resetAmount);

                sendWarnAndAction(p, resetAmount);
            }), 0L, 20 * 3);
    }

	static int nextState(int amount, boolean inMist, boolean inStorm) {
		return inMist ? Math.max(0, amount - (inStorm ? STORM_LOSS : LOSS)) : Math.min(FULL, amount + RECOVERY);
	}

	private void sendWarnAndAction(@NotNull Player player, int nextAmount) {
		if (nextAmount <= 20) {
			player.setFreezeTicks(400);
			player.sendActionBar(ColorUtils.chat(String.format("&4&l[ 빙결수치 경고 : %d%% ]", nextAmount)));

			if (nextAmount == 0) {
				player.damage(9.0, DamageSource.builder(FrostCurse.TYPE == null ? DamageType.FREEZE : FrostCurse.TYPE).build());
				player.getWorld().playSound(player, Sound.BLOCK_BELL_USE, 1.0f, 0.4f);
			} else {
				//p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_HURT_FREEZE, 1.0f, 1.0f);
				player.getWorld().spawnParticle(Particle.SNOWFLAKE, player.getLocation(), 25, 0.7, 1, 0.7, 0.01);
			}
		}
	}

	public boolean isTaskRunning() {
		return this.task != null;
	}

	/**
	 * Only called when Server is closing.
	 * Icing scheduler is built never to be stopped.
	 */
	@Override
    public void stopTask() {
        if (this.task == null) return;
        this.task.cancel();
        this.task = null;

		Bukkit.getOnlinePlayers().stream()
						.filter(Player::isValid).forEach(bar::removeBar);

		log.warn("Icing Scheduler stopped. Check if it's valid.");
    }
}

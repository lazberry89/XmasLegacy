package org.lazberry.xmaslegacy.wild.frozen;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemAttributeModifiers;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import net.kyori.adventure.key.Key;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.icing.IcingBossBarManager;
import org.lazberry.xmaslegacy.icing.PlayerIcingStateReduceEvent;
import org.lazberry.xmaslegacy.user.UserManager;
import org.lazberry.xmaslegacy.utils.ColorUtils;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Frozen: a rotten body with a Slaughter axe that, instead of dying, sheds its skin and rises as bare ice.
 * A silent zombie does the thinking; its look comes from {@link FrozenModel}, its blows, voice and cold from here.
 * It is never saved: an unloaded chunk drops it.
 */
@Components.Include(type = ServerType.WILD)
public class FrozenMob {
	private static final double BODY_HEALTH = 40, ICE_HEALTH = 30;
	private static final double BODY_DAMAGE = 30, ICE_DAMAGE = 26; // players take half + 1 on easy (16 and 14), 1.5 times on hard
	private static final double BODY_SPEED = 0.2, ICE_SPEED = 0.33; // ice: faster than a walking player, slower than a sprinting one
	// Blocks between the two hitboxes. The blow reaches further than where it starts: it lands 15 ticks later.
	private static final double START_REACH = 1.8, HIT_REACH = 2.8;
	private static final int ATTACK_EVERY = 40;
	private static final int CHILL_PER_HIT = 10;
	private static final int ICE_EXP = 20;
	// Lengths in ticks of the animations written by design/mobs/frozen/motion.py
	private static final int SWING_HIT = 15;
	static final int CHANGE = 56, CHANGE_FREEZE = 20, CHANGE_ROAR = 38;
	private static final int BURST = 25;
	private static final int PRINT_LASTS = 120, PRINT_MELTS = 40;

	private final XmasLegacy plugin;
	private final UserManager um;
	private final IcingBossBarManager bar;
	private final Map<UUID, State> mobs = new HashMap<>();

	private static final class State {
		private boolean ice, changing, swinging, striking, leftFoot;
		private Location last;
		private int age;
	}

	@Inject
	public FrozenMob(XmasLegacy plugin, UserManager um, IcingBossBarManager bar) {
		this.plugin = plugin;
		this.um = um;
		this.bar = bar;
	}

	public void spawn(@NotNull Location at, boolean ice) {
		Zombie mob = at.getWorld().spawn(at, Zombie.class, false, z -> { // false: no baby, no chicken, no random gear
			z.setPersistent(false);
			z.setSilent(true);
			z.setCanBreakDoors(false);
			z.setCanPickupItems(false);
			z.getEquipment().clear();
			set(z, Attribute.SCALE, 1.45); // the hitbox reaches the top of the skull
			set(z, Attribute.SPAWN_REINFORCEMENTS, 0);
			set(z, Attribute.FOLLOW_RANGE, 32);
			shape(z, ice);
			if (!ice) {
				z.getEquipment().setItemInMainHand(axe());
				z.getEquipment().setItemInMainHandDropChance(0);
			}
		});
		if (!mob.isValid()) return; // another plugin refused it
		State state = new State();
		state.ice = ice;
		state.last = mob.getLocation();
		mobs.put(mob.getUniqueId(), state);
		if (modelled()) FrozenModel.wear(mob, ice ? FrozenModel.ICE : FrozenModel.BODY);
		mob.getScheduler().runAtFixedRate(plugin, t -> live(mob, state), () -> mobs.remove(mob.getUniqueId()), 10, 10);
	}

	private static void shape(Zombie mob, boolean ice) {
		set(mob, Attribute.MAX_HEALTH, ice ? ICE_HEALTH : BODY_HEALTH);
		set(mob, Attribute.ATTACK_DAMAGE, ice ? ICE_DAMAGE : BODY_DAMAGE);
		set(mob, Attribute.MOVEMENT_SPEED, ice ? ICE_SPEED : BODY_SPEED);
		set(mob, Attribute.KNOCKBACK_RESISTANCE, ice ? 0.3 : 1); // only the lighter ice body can be pushed back
		mob.setHealth(ice ? ICE_HEALTH : BODY_HEALTH);
		mob.customName(ColorUtils.chat(ice ? "&b빙결화된 프로즌" : "&3프로즌"));
	}

	private static void set(Zombie mob, Attribute attribute, double value) {
		AttributeInstance instance = mob.getAttribute(attribute);
		if (instance != null) instance.setBaseValue(value);
	}

	/** Without the item's own damage, so {@link #BODY_DAMAGE} is what it deals. */
	private static ItemStack axe() {
		ItemStack axe = new ItemStack(Material.STONE_AXE);
		Enchantment slaughter = RegistryAccess.registryAccess().getRegistry(RegistryKey.ENCHANTMENT).get(Key.key("xmaslegacy", "slaughter"));
		axe.editMeta(meta -> {
			meta.setUnbreakable(true);
			if (slaughter != null) meta.addEnchant(slaughter, 1, true); // null: XmasEnchants is not installed
		});
		axe.setData(DataComponentTypes.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.itemAttributes().build());
		return axe;
	}

	static boolean modelled() {
		return Bukkit.getPluginManager().isPluginEnabled("BetterModel");
	}

	public boolean isFrozen(@NotNull Entity entity) {
		return mobs.containsKey(entity.getUniqueId());
	}

	public boolean isChanging(@NotNull Entity entity) {
		State state = mobs.get(entity.getUniqueId());
		return state != null && state.changing;
	}

	private void live(Zombie mob, State state) {
		Location now = mob.getLocation();
		boolean moving = now.getWorld() == state.last.getWorld() && now.distanceSquared(state.last) > 0.04;
		state.last = now;
		state.age++;
		now.getWorld().spawnParticle(Particle.SNOWFLAKE, now.clone().add(0, 1.2, 0), state.ice ? 5 : 3, 0.4, 0.8, 0.4, 0.01);
		now.getWorld().spawnParticle(Particle.WHITE_ASH, now.clone().add(0, 0.3, 0), 6, 0.6, 0.2, 0.6, 0);
		if (state.changing) return;
		if (moving && mob.isOnGround()) print(now, state.leftFoot = !state.leftFoot);
		LivingEntity target = mob.getTarget();
		if (target != null && inReach(mob, target, START_REACH)) swing(mob, target); // a zombie itself waits until it is closer
		if (moving && state.age % 2 == 0) {
			if (state.ice) play(now, Sound.BLOCK_AMETHYST_BLOCK_STEP, 0.7f, 0.5f);
			else play(now, Sound.ENTITY_SKELETON_STEP, 0.8f, 0.5f);
		}
		if (moving && !state.ice && state.age % 4 == 1) play(now, Sound.BLOCK_GRINDSTONE_USE, 0.12f, 0.5f); // the axe drags
		if (ThreadLocalRandom.current().nextInt(14) == 0) {
			play(now, state.ice ? Sound.ENTITY_BREEZE_IDLE_GROUND : Sound.ENTITY_STRAY_AMBIENT, 1f, 0.5f);
			play(now, Sound.ENTITY_PLAYER_BREATH, 0.6f, 0.5f);
		}
	}

	/** A foot of ice left on the ground for a while. A display, so the land itself stays as it is. */
	private void print(Location at, boolean left) {
		double yaw = Math.toRadians(at.getYaw()), side = left ? 0.22 : -0.22;
		Location spot = at.clone().add(Math.cos(yaw) * side, 0.005, Math.sin(yaw) * side);
		spot.setPitch(0);
		BlockDisplay print = at.getWorld().spawn(spot, BlockDisplay.class, d -> {
			d.setPersistent(false);
			d.setBlock(Material.PACKED_ICE.createBlockData());
			d.setTransformation(flat(0.3f, 0.5f));
			d.setBrightness(new Display.Brightness(10, 10)); // glows faintly, like its ice
		});
		later(print, PRINT_LASTS, () -> {
			print.setInterpolationDelay(0);
			print.setInterpolationDuration(PRINT_MELTS);
			print.setTransformation(flat(0, 0));
		});
		later(print, PRINT_LASTS + PRINT_MELTS, print::remove);
	}

	private static Transformation flat(float width, float length) {
		return new Transformation(new Vector3f(-width / 2, 0, -length / 2), new Quaternionf(), new Vector3f(width, 0.02f, length), new Quaternionf());
	}

	/**
	 * The zombie's own attack lands at once; this turns it into a swing that lands when the arm comes down.
	 * @return true when this is the swing landing, false when the attack has to be called off
	 */
	boolean swing(@NotNull Zombie mob, @NotNull LivingEntity victim) {
		State state = mobs.get(mob.getUniqueId());
		if (state.striking) return true;
		if (state.swinging || state.changing) return false;
		state.swinging = true;
		if (modelled()) FrozenModel.attack(mob, state.ice ? FrozenModel.ICE : FrozenModel.BODY);
		play(mob.getLocation(), state.ice ? Sound.ENTITY_BREEZE_INHALE : Sound.ENTITY_STRAY_HURT, 0.8f, 0.5f);
		later(mob, SWING_HIT, () -> {
			if (state.changing) return;
			play(mob.getLocation(), Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1f, 0.5f);
			if (!inReach(mob, victim, HIT_REACH)) return; // stepped out of it
			state.striking = true;
			try {
				mob.attack(victim);
			} finally {
				state.striking = false;
			}
		});
		later(mob, ATTACK_EVERY, () -> state.swinging = false);
		return false;
	}

	private static boolean inReach(Zombie mob, LivingEntity victim, double reach) {
		return victim.isValid() && victim.getWorld() == mob.getWorld() && mob.hasLineOfSight(victim)
				&& mob.getBoundingBox().expand(reach, 1.4, reach).overlaps(victim.getBoundingBox());
	}

	void landed(@NotNull Entity mob, @NotNull Entity victim) {
		if (!mobs.get(mob.getUniqueId()).ice) return;
		play(victim.getLocation(), Sound.BLOCK_GLASS_BREAK, 0.8f, 0.7f);
		victim.getWorld().spawnParticle(Particle.ITEM_SNOWBALL, victim.getLocation().add(0, 1, 0), 14, 0.3, 0.4, 0.3, 0.05);
		if (victim instanceof Player player) chill(player);
	}

	/** Through the same event as the cold itself, so the Warmth enchantment softens it too. */
	private void chill(Player player) {
		var user = um.getUser(player.getUniqueId());
		if (user == null || user.isImmuneToIcing()) return;
		int before = user.getIcingState();
		var event = new PlayerIcingStateReduceEvent(player, user, before, Math.max(0, before - CHILL_PER_HIT));
		if (!event.callEvent()) return;
		user.setIcingState(event.getNextAmount());
		bar.updateBar(player, user.getIcingState());
		play(player.getLocation(), Sound.ENTITY_PLAYER_HURT_FREEZE, 1f, 0.8f);
	}

	void hurt(@NotNull Entity mob) {
		boolean ice = mobs.get(mob.getUniqueId()).ice;
		play(mob.getLocation(), ice ? Sound.BLOCK_GLASS_HIT : Sound.ENTITY_SKELETON_HORSE_HURT, 1f, 0.6f);
		play(mob.getLocation(), ice ? Sound.BLOCK_AMETHYST_CLUSTER_HIT : Sound.ENTITY_STRAY_HURT, 1f, 0.6f);
	}

	/** @return the health to go on with as ice, or null when it was ice already and really dies */
	@Nullable Double die(@NotNull Zombie mob) {
		State state = mobs.get(mob.getUniqueId());
		if (state.ice) {
			shatter(mob);
			return null;
		}
		state.ice = state.changing = true;
		shape(mob, true);
		mob.setFireTicks(0);
		mob.setAware(false); // stands still but still falls
		mob.getEquipment().setItemInMainHand(null);
		if (modelled()) FrozenModel.change(mob);

		play(mob.getLocation(), Sound.ENTITY_STRAY_DEATH, 1f, 0.5f);
		play(mob.getLocation(), Sound.ENTITY_PLAYER_HURT_FREEZE, 1f, 0.5f);
		later(mob, CHANGE_FREEZE, () -> {
			play(mob.getLocation(), Sound.BLOCK_GLASS_BREAK, 1f, 0.5f);
			play(mob.getLocation(), Sound.BLOCK_HONEY_BLOCK_BREAK, 1f, 0.6f);
			burst(mob.getLocation(), 25);
		});
		later(mob, CHANGE_ROAR, () -> {
			play(mob.getLocation(), Sound.ENTITY_WARDEN_ROAR, 0.8f, 1.6f);
			play(mob.getLocation(), Sound.BLOCK_AMETHYST_CLUSTER_BREAK, 1f, 0.5f);
			burst(mob.getLocation(), 40);
		});
		later(mob, CHANGE, () -> {
			if (modelled()) FrozenModel.takeOff(mob, FrozenModel.BODY);
			mob.setAware(true);
			state.changing = false;
		});
		return ICE_HEALTH;
	}

	private void shatter(Zombie mob) {
		Location at = mob.getLocation();
		play(at, Sound.ENTITY_STRAY_DEATH, 1f, 0.5f);
		play(at, Sound.BLOCK_GLASS_BREAK, 0.7f, 0.5f);
		if (modelled()) {
			mob.setInvisible(true); // the vanilla body would show once the model is off
			FrozenModel.crumble(mob);
		}
		Bukkit.getScheduler().runTaskLater(plugin, () -> {
			play(at, Sound.BLOCK_GLASS_BREAK, 1.2f, 0.5f);
			play(at, Sound.ENTITY_GENERIC_EXPLODE, 0.5f, 1.6f);
			burst(at, 60);
		}, BURST);
	}

	int exp() {
		return ICE_EXP;
	}

	private static void burst(Location at, int count) {
		Location middle = at.clone().add(0, 1, 0);
		at.getWorld().spawnParticle(Particle.BLOCK, middle, count, 0.5, 0.7, 0.5, 0.1, Material.BLUE_ICE.createBlockData());
		at.getWorld().spawnParticle(Particle.SNOWFLAKE, middle, count / 2, 0.4, 0.6, 0.4, 0.12);
	}

	/** Dropped when the mob is gone by then. */
	private void later(Entity mob, int ticks, Runnable run) {
		mob.getScheduler().runDelayed(plugin, t -> {
			if (!mob.isDead()) run.run();
		}, null, ticks);
	}

	private static void play(Location at, Sound sound, float volume, float pitch) {
		at.getWorld().playSound(at, sound, SoundCategory.HOSTILE, volume, pitch);
	}
}

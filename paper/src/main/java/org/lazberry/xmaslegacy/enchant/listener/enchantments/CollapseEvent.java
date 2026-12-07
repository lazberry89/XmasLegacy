package org.lazberry.xmaslegacy.enchant.listener.enchantments;

import lombok.Getter;
import lombok.Setter;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

/** Fired when armor with the Collapse curse breaks, before the wearer turns invulnerable and explodes. */
@Getter
@Setter
public class CollapseEvent extends Event implements Cancellable {
	private static final HandlerList handlers = new HandlerList();
	/** The wearer: a player or a mob. */
	private final LivingEntity entity;
	private final ItemStack brokenItem;
	private final int level;
	private float power;
	private int invulnerableTicks;
	private boolean breakBlocks;
	private boolean setFire;
	private boolean cancelled;

	public CollapseEvent(LivingEntity entity, ItemStack brokenItem, int level, float power, int invulnerableTicks, boolean breakBlocks, boolean setFire) {
		this.entity = entity;
		this.brokenItem = brokenItem;
		this.level = level;
		this.power = power;
		this.invulnerableTicks = invulnerableTicks;
		this.breakBlocks = breakBlocks;
		this.setFire = setFire;
	}

	@Override
	public @NotNull HandlerList getHandlers() {
		return handlers;
	}

	public static HandlerList getHandlerList() {
		return handlers;
	}
}

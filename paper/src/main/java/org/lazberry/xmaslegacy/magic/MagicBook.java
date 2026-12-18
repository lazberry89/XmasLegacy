package org.lazberry.xmaslegacy.magic;

import java.util.List;
import org.bukkit.entity.Entity;
import org.bukkit.Bukkit;
import io.papermc.paper.math.Rotation;
import io.th0rgal.oraxen.api.OraxenItems;
import lombok.Data;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Display;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Transformation;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.Constants;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.KeyUtils;

@Data
@Components.Include(type = {ServerType.MAIN, ServerType.WILD})
public class MagicBook {
	public static final NamespacedKey key = KeyUtils.get("book");


	public MagicBook() {}

	@Contract(pure = true)
    private static @NotNull ItemStack book(@NotNull String oraxenId) {
        if (OraxenItems.exists(oraxenId)) {
            return OraxenItems.getItemById(oraxenId).build();
        }
        return new ItemStack(Material.BARRIER);
    }

	public boolean exists() {
		return !entities(key).isEmpty();
	}

	/** The teleport book, turned towards whoever spawns it ({@code yaw} is their facing). */
	public void spawn(Location loc, float yaw) {
		spawn(loc, yaw, key, Constants.SELECT_BOOK, Color.RED, "&c&k#####");
	}

	public void remove() {
		entities(key).forEach(Entity::remove);
	}

	/** A floating Oraxen book with a click box under it, both tagged with {@code tag}. Also used by the job book. */
	public static void spawn(@NotNull Location loc, float yaw, @NotNull NamespacedKey tag, @NotNull String oraxenId, @NotNull Color glow, @NotNull String name) {
		loc.getWorld().spawn(loc.clone().add(0.5, 1.5, 0.5).setRotation(Rotation.rotation(yaw + 180, 0)), ItemDisplay.class, i -> {
			i.setItemStack(book(oraxenId));
			i.setBrightness(new Display.Brightness(8, 8));
			Transformation tr = i.getTransformation();
			tr.getScale().set(1.3f, 1.3f, 1.3f);

			i.getPersistentDataContainer().set(tag, PersistentDataType.STRING, "rpgbook");
			i.customName(ColorUtils.chat(name));
			i.setCustomNameVisible(true);
			i.setGlowColorOverride(glow);
			i.setGlowing(true);
		});
		loc.getWorld().spawn(loc.clone().add(0.5, 0.5, 0.5), Interaction.class, i -> {
			i.setResponsive(true);
			i.setInteractionWidth(0.8f);
			i.setInteractionHeight(1.2f);
			KeyUtils.set(i, tag, "rpgbook");
		});
	}

    /** By tag, so the book is still found after a restart. Only in loaded chunks. */
    public static List<Entity> entities(@NotNull NamespacedKey tag) {
    	return Bukkit.getWorlds().stream()
    			.flatMap(w -> w.getEntities().stream())
    			.filter(e -> KeyUtils.hasKey(e, tag))
    			.toList();
    }
}

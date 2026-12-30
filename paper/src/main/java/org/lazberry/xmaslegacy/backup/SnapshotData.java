package org.lazberry.xmaslegacy.backup;

import com.google.gson.Gson;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.bags.Bag;
import org.lazberry.xmaslegacy.user.User;
import org.lazberry.xmaslegacy.utils.InventorySerializer;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.function.Supplier;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/** What a snapshot holds. The inventories are {@link InventorySerializer} strings, {@code user} is {@link User#toJson()}. */
public record SnapshotData(String user, String inventory, String ender, String bag,
                           int level, float exp, double health, int food, float saturation) {
	private static final Gson GSON = new Gson();

	/** Main thread. The returned supplier does the slow part and may run anywhere. */
	static @NotNull Supplier<SnapshotData> capture(@NotNull Player p, @NotNull User user, @NotNull Bag bag) {
		ItemStack[] inventory = copy(p.getInventory().getContents()), ender = copy(p.getEnderChest().getContents()), bagged = copy(bag.getContents());
		String json = user.toJson();
		int level = p.getLevel(), food = p.getFoodLevel();
		float exp = p.getExp(), saturation = p.getSaturation();
		double health = p.getHealth();
		return () -> new SnapshotData(json, InventorySerializer.serializeContents(inventory), InventorySerializer.serializeContents(ender),
				InventorySerializer.serializeContents(bagged), level, exp, health, food, saturation);
	}

	/** getContents hands out live items: what happens to them later must not reach the snapshot. */
	private static ItemStack[] copy(ItemStack[] items) {
		return Arrays.stream(items).map(i -> i == null ? null : i.clone()).toArray(ItemStack[]::new);
	}

	/** Main thread. */
	static void applyItems(@NotNull Player p, @NotNull Bag bag, @NotNull SnapshotData data, @NotNull Items items) {
		p.getInventory().setContents(items.inventory);
		p.getEnderChest().setContents(items.ender);
		bag.getInv().setContents(items.bag);
		p.setLevel(data.level);
		p.setExp(data.exp);
		p.setFoodLevel(data.food);
		p.setSaturation(data.saturation);
		var max = p.getAttribute(Attribute.MAX_HEALTH);
		p.setHealth(max == null ? data.health : Math.min(data.health, max.getValue()));
	}

	record Items(ItemStack[] inventory, ItemStack[] ender, ItemStack[] bag) {}

	/** Slow with full shulkers: off the main thread. */
	@NotNull Items items() throws Exception {
		return new Items(InventorySerializer.deserializeContents(inventory), InventorySerializer.deserializeContents(ender),
				InventorySerializer.deserializeContents(bag));
	}

	byte[] pack() {
		var bytes = new ByteArrayOutputStream();
		try (var out = new OutputStreamWriter(new GZIPOutputStream(bytes), StandardCharsets.UTF_8)) {
			GSON.toJson(this, out);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		return bytes.toByteArray();
	}

	static @NotNull SnapshotData unpack(byte[] packed) {
		try (var in = new InputStreamReader(new GZIPInputStream(new ByteArrayInputStream(packed)), StandardCharsets.UTF_8)) {
			return GSON.fromJson(in, SnapshotData.class);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}

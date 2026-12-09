package org.lazberry.xmaslegacy.gacha;

import io.th0rgal.oraxen.api.OraxenItems;
import lombok.extern.slf4j.Slf4j;
import net.kyori.adventure.text.Component;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.Initiator;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.KeyUtils;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Which items are HMCCosmetics cosmetics, so right-clicking one unlocks it (permission hmccosmetics.cosmetic.&lt;id&gt;).
 * An item is one if it carries the "cosmetic" tag (set by /gacha cosmetictag), or if its Oraxen id is listed in
 * cosmetic-tags.yml, which also covers copies already sitting in gacha bundles.
 */
@Slf4j
@Components.Exclude(type = ServerType.LOBBY)
public class CosmeticTags implements Initiator {
	public static final String TAG = "cosmetic";
	private static final String HINT = "&e▶ 우클릭하여 치장을 획득하세요";

	private final File file;
	/** Oraxen item id -> cosmetic id. */
	private final Map<String, String> byOraxen = new ConcurrentHashMap<>();

	@Inject
	public CosmeticTags(XmasLegacy plugin) {
		this.file = new File(plugin.getDataFolder(), "cosmetic-tags.yml");
	}

	@Override
	public void init() {
		YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
		ConfigurationSection section = config.getConfigurationSection("oraxen");
		if (section != null)
			for (String key : section.getKeys(false)) {
				String id = section.getString(key);
				if (id != null && !id.isBlank()) byOraxen.put(key, id);
			}
		log.info("Loaded {} cosmetic tags", byOraxen.size());
	}

	@Override
	public void close() {
		byOraxen.clear();
	}

	public static @NotNull String permission(@NotNull String cosmeticId) {
		return "hmccosmetics.cosmetic." + cosmeticId;
	}

	/** The cosmetic this item unlocks, or null when it is not one. */
	public @Nullable String cosmeticOf(@Nullable ItemStack item) {
		if (item == null || item.getType().isAir()) return null;
		String tagged = item.getPersistentDataContainer().get(KeyUtils.get(TAG), PersistentDataType.STRING);
		if (tagged != null) return tagged;
		String oraxen = OraxenItems.getIdByItem(item);
		return oraxen == null ? null : byOraxen.get(oraxen);
	}

	/**
	 * Tags the item and, for an Oraxen item, remembers its id in cosmetic-tags.yml so every copy counts.
	 * @return the Oraxen id that was remembered, or null for a plain item
	 */
	public @Nullable String tag(@NotNull ItemStack item, @NotNull String cosmeticId) {
		markAndHint(item, cosmeticId);
		String oraxen = OraxenItems.getIdByItem(item);
		if (oraxen != null) {
			byOraxen.put(oraxen, cosmeticId);
			save();
		}
		return oraxen;
	}

	/** A copy of a cosmetic item with the tag and the right-click hint, for handing out. Other items come back as they are. */
	public @NotNull ItemStack decorate(@NotNull ItemStack item) {
		String id = cosmeticOf(item);
		if (id == null) return item;
		ItemStack copy = item.clone();
		markAndHint(copy, id);
		return copy;
	}

	private static void markAndHint(@NotNull ItemStack item, @NotNull String cosmeticId) {
		item.editMeta(meta -> {
			meta.getPersistentDataContainer().set(KeyUtils.get(TAG), PersistentDataType.STRING, cosmeticId);
			Component hint = ColorUtils.chat(HINT);
			List<Component> lore = meta.lore() == null ? new ArrayList<>() : new ArrayList<>(meta.lore());
			if (!lore.contains(hint)) lore.add(hint);
			meta.lore(lore);
		});
	}

	private synchronized void save() {
		YamlConfiguration config = new YamlConfiguration();
		config.options().setHeader(List.of("Oraxen 아이템 ID: HMCCosmetics 치장 ID", "이 아이템을 우클릭하면 hmccosmetics.cosmetic.<치장 ID> 권한이 지급돼요."));
		byOraxen.forEach((oraxen, id) -> config.set("oraxen." + oraxen, id));
		try {
			config.save(file);
		} catch (IOException e) {
			log.error("Could not save {}", file, e);
		}
	}
}

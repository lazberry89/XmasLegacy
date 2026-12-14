package org.lazberry.xmaslegacy.shop.goods;

import lombok.extern.slf4j.Slf4j;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.Initiator;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.utils.ConfigBuilder;
import org.lazberry.xmaslegacy.utils.InventorySerializer;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Components.Exclude(type = ServerType.LOBBY)
public class GoodsConfig implements Initiator {
	private final File dataFolder;
	private YamlConfiguration config;
	private File file;

	@Inject
	public GoodsConfig(XmasLegacy plugin) {
		this.dataFolder = plugin.getDataFolder();
	}

	@Override
	public void init() {
		file = new File(dataFolder, "goods.yml");

		if (!dataFolder.exists() && !dataFolder.mkdirs()) {
			log.error("Failed to create directories for goods.");
			return;
		}

		if (!file.exists()) {
			try {
				if (file.createNewFile()) {
					log.info("Successfully created goods files.");
				}
			} catch (IOException e) {
				log.error("Exception occurred while initiating goods files.", e);
			}
		}
		this.config = YamlConfiguration.loadConfiguration(file);
	}

	public void saveSync(Map<String, Goods> values, Map<String, List<String>> sets) {
		synchronized (this) {
			var builder = ConfigBuilder.create();
			for (var goods : values.values()) {
				String path = "goods." + goods.getName() + ".";
				builder.set(path + "item", InventorySerializer.serializeContents(goods.getItem()));
				builder.set(path + "initial-price", goods.getInitialPrice());
				builder.set(path + "change_name", goods.isChangeName());
				builder.set(path + "display-name", goods.getDisplayName());
				builder.set(path + "stock", goods.getStock());
			}
			sets.forEach((name, goods) -> builder.set("sets." + name, goods));
			this.config = builder.save(file).build();
		}
	}

	public Map<String, Goods> loadSync() {
		synchronized (this) {
			ConfigurationSection section = config.getConfigurationSection("goods");
			if (section == null) return new HashMap<>();

			Map<String, Goods> result = new HashMap<>();
			for (String key : section.getKeys(false)) {
				String path = "goods." + key + ".";
				ItemStack[] item;
				try {
					item = InventorySerializer.deserializeContents(config.getString(path + "item"));
				} catch (Exception e) {
					log.warn("Failed to load goods.{}", key, e);
					continue;
				}
				if (item.length == 0 || item[0] == null) {
				    log.warn("goods.{} has no item", key);
				    continue;
				}
				int price = config.getInt(path + "initial-price");
				boolean changeName = config.getBoolean(path + "change_name", false);
				Goods g = new Goods(key, item[0], price, changeName);
				g.setDisplayName(config.getString(path + "display-name", key));
				g.setStock(config.getInt(path + "stock", Goods.UNLIMITED)); // none saved: made before stock, unlimited
				result.put(key, g);
			}
			return result;
		}
	}

	/** Set name to the names of its goods, in order. */
	public Map<String, List<String>> loadSets() {
		synchronized (this) {
			ConfigurationSection section = config.getConfigurationSection("sets");
			if (section == null) return new HashMap<>();

			Map<String, List<String>> result = new HashMap<>();
			for (String name : section.getKeys(false)) result.put(name, List.copyOf(section.getStringList(name)));
			return result;
		}
	}

	public CompletableFuture<Void> saveAsync(Map<String, Goods> values, Map<String, List<String>> sets) {
		return CompletableFuture.runAsync(() -> saveSync(values, sets));
	}

	public CompletableFuture<Map<String, Goods>> loadAsync() {
		return CompletableFuture.supplyAsync(this::loadSync);
	}
}

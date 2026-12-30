package io.th0rgal.oraxen.api;
public class OraxenItems { public static io.th0rgal.oraxen.items.ItemBuilder getItemById(String id) { return new io.th0rgal.oraxen.items.ItemBuilder(id); }
	public static String getIdByItem(org.bukkit.inventory.ItemStack i) { return i.getPersistentDataContainer().get(org.bukkit.NamespacedKey.fromString("oraxen:id"), org.bukkit.persistence.PersistentDataType.STRING); } }

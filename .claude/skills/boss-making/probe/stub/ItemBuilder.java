package io.th0rgal.oraxen.items;
import org.bukkit.*; import org.bukkit.inventory.ItemStack;
public class ItemBuilder { final String id; public ItemBuilder(String id) { this.id = id; }
	public ItemStack build() { var i = new ItemStack(Material.PAPER); i.editMeta(m -> { m.setItemModel(NamespacedKey.fromString("oraxen:" + id)); m.getPersistentDataContainer().set(NamespacedKey.fromString("oraxen:id"), org.bukkit.persistence.PersistentDataType.STRING, id); }); return i; } }

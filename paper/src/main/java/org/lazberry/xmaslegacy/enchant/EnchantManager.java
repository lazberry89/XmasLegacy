package org.lazberry.xmaslegacy.enchant;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemRarity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Range;
import org.lazberry.xmaslegacy.Constants;
import org.lazberry.xmaslegacy.enchant.listener.xmaslegacy.EnchantBrokenPreventedEvent;
import org.lazberry.xmaslegacy.enchant.listener.xmaslegacy.EnchantDowngradePreventEvent;
import org.lazberry.xmaslegacy.enchant.transcend.TranscendOption;
import org.lazberry.xmaslegacy.enchant.transcend.Transcendence;
import org.lazberry.xmaslegacy.framework.Initiator;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.KeyUtils;

import java.util.ArrayList;
import java.util.List;

@Components.Exclude(type = ServerType.LOBBY)
public class EnchantManager implements Initiator {
    public static final NamespacedKey key = KeyUtils.get("enchant");
	public static final NamespacedKey enchantAmountKey = KeyUtils.get("enchant_amount");
	public static final NamespacedKey enchantReductionKey = KeyUtils.get("enchant_reduction");

    private static final Component LEVEL_1 = ColorUtils.chat("&e★☆☆☆☆☆☆&6☆☆&c☆");
    private static final Component LEVEL_2 = ColorUtils.chat("&e★★☆☆☆☆☆&6☆☆&c☆");
    private static final Component LEVEL_3 = ColorUtils.chat("&e★★★☆☆☆☆&6☆☆&c☆");
    private static final Component LEVEL_4 = ColorUtils.chat("&e★★★★☆☆☆&6☆☆&c☆");
    private static final Component LEVEL_5 = ColorUtils.chat("&e★★★★★☆☆&6☆☆&c☆");
    private static final Component LEVEL_6 = ColorUtils.chat("&e★★★★★★☆&6☆☆&c☆");
    private static final Component LEVEL_7 = ColorUtils.chat("&e★★★★★★★&6☆☆&c☆");
    private static final Component LEVEL_8 = ColorUtils.chat("&e★★★★★★★&6★☆&c☆");
    private static final Component LEVEL_9 = ColorUtils.chat("&e★★★★★★★&6★★&c☆");
    private static final Component LEVEL_10 = ColorUtils.chat("&e★★★★★★★&6★★&c★");
    private static final List<Component> LORE_LIST = List.of(
            LEVEL_1, LEVEL_2, LEVEL_3, LEVEL_4, LEVEL_5,
            LEVEL_6, LEVEL_7, LEVEL_8, LEVEL_9, LEVEL_10
    );

    public static final Component PRISM = ColorUtils.chat("&#C822FF★&#B22CFC★&#9C36F8★&#853FF5★&#6F49F2★&#5953EE★&#435DEB★&#2C66E8★&#1670E4★&#007AE1★");

    public EnchantManager() {}

	public boolean isEnchantableMaterial(Material material) {
		String name = material.name().toLowerCase();
		return name.contains("pickaxe") || name.contains("sword") || name.contains("axe")
				|| name.contains("shovel") || name.contains("helmet") || name.contains("chestplate")
				|| name.contains("leggings") || name.contains("boots");
	}

	/** Weapons get 60% of the level's bonus: enchants' own abilities make up the rest of the gap, so 8강 stays a bit ahead of a fully enchanted sword. */
	static final double WEAPON_BONUS_SCALE = 0.6;

	private double getMaxRatio(int lvl) {
		if (lvl < 1 || lvl - 1 >= Constants.ENCHANT_MULTIPLIERS.size()) return 0.0;
		double multiplier = Constants.ENCHANT_MULTIPLIERS.get(lvl - 1);
		return (multiplier - 1.0) / 2.5;
	}

	public double calculateArmorReduction(Material type, int lvl) {
		double maxRatio = getMaxRatio(lvl);

		String name = type.name();
		if (name.endsWith("_CHESTPLATE")) return 30.0 * maxRatio;
		if (name.endsWith("_LEGGINGS")) return 22.0 * maxRatio;
		if (name.endsWith("_HELMET")) return 14.0 * maxRatio;
		if (name.endsWith("_BOOTS")) return 14.0 * maxRatio;
		return 0.0;
	}

	public double calculateArmorExtraHealth(Material type, int lvl) {
		double maxRatio = getMaxRatio(lvl);

		String name = type.name();
		if (name.endsWith("_CHESTPLATE")) return 18.0 * maxRatio;
		if (name.endsWith("_LEGGINGS")) return 15.0 * maxRatio;
		if (name.endsWith("_HELMET")) return 11.0 * maxRatio;
		if (name.endsWith("_BOOTS")) return 11.0 * maxRatio;
		return 0.0;
	}

	private double getBaseArmor(Material material) {
		String name = material.name();
		if (name.endsWith("_HELMET")) {
			if (name.startsWith("LEATHER")) return 2.0;
			if (name.startsWith("GOLDEN") || name.startsWith("CHAINMAIL") || name.startsWith("IRON") || name.startsWith("TURTLE")) return 3.0;
			if (name.startsWith("DIAMOND") || name.startsWith("NETHERITE")) return 4.0;
		} else if (name.endsWith("_CHESTPLATE")) {
			if (name.startsWith("LEATHER")) return 4.0;
			if (name.startsWith("GOLDEN") || name.startsWith("CHAINMAIL")) return 6.0;
			if (name.startsWith("IRON")) return 7.0;
			if (name.startsWith("DIAMOND") || name.startsWith("NETHERITE")) return 9.0;
		} else if (name.endsWith("_LEGGINGS")) {
			if (name.startsWith("LEATHER")) return 3.0;
			if (name.startsWith("GOLDEN")) return 4.0;
			if (name.startsWith("CHAINMAIL")) return 5.0;
			if (name.startsWith("IRON")) return 6.0;
			if (name.startsWith("DIAMOND") || name.startsWith("NETHERITE")) return 7.0;
		} else if (name.endsWith("_BOOTS")) {
			if (name.startsWith("LEATHER") || name.startsWith("GOLDEN") || name.startsWith("CHAINMAIL")) return 2.0;
			if (name.startsWith("IRON")) return 3.0;
			if (name.startsWith("DIAMOND") || name.startsWith("NETHERITE")) return 4.0;
		}
		return 0.0;
	}

	private EquipmentSlotGroup getArmorSlotGroup(Material material) {
		String name = material.name();
		if (name.endsWith("_HELMET")) return EquipmentSlotGroup.HEAD;
		if (name.endsWith("_CHESTPLATE")) return EquipmentSlotGroup.CHEST;
		if (name.endsWith("_LEGGINGS")) return EquipmentSlotGroup.LEGS;
		if (name.endsWith("_BOOTS")) return EquipmentSlotGroup.FEET;
		return EquipmentSlotGroup.ARMOR;
	}

	public boolean setEnchantable(ItemStack item) {
		if (item == null) return false;
		if (!isEnchantableMaterial(item.getType())) return false;
		KeyUtils.set(item, key, 1);
		item.editMeta(meta -> {
			meta.setRarity(ItemRarity.EPIC);
			meta.setEnchantmentGlintOverride(true);
			List<Component> lore = new ArrayList<>(List.of(LEVEL_1, ColorUtils.chat("&7강화가능")));
			meta.lore(lore);
		});
		updateItemBuffs(item, 1);
		return true;
	}

    @Range(from = 1, to = 10)
    public @NotNull Component getLore(int lvl) {
        return LORE_LIST.get(Math.clamp(lvl - 1, 0, 9));
    }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public boolean isEnchantable(@NotNull ItemStack item) {
        return getEnchantLevel(item) != null;
    }

    public @Nullable Integer getEnchantLevel(@NotNull ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return null;

        PersistentDataContainer container = meta.getPersistentDataContainer();
        return container.get(key, PersistentDataType.INTEGER);
    }

    public void editTag(@NotNull ItemStack item, int lvl) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;
        meta.getPersistentDataContainer().set(key, PersistentDataType.INTEGER, lvl);
        item.setItemMeta(meta);
    }

	private double getBaseDamage(Material material) {
		String name = material.name();
		if (name.endsWith("_SWORD")) {
			if (name.startsWith("WOODEN") || name.startsWith("GOLDEN")) return 4.0;
			if (name.startsWith("STONE")) return 5.0;
			if (name.startsWith("IRON")) return 6.0;
			if (name.startsWith("DIAMOND")) return 7.0;
			if (name.startsWith("NETHERITE")) return 8.0;
		} else if (name.endsWith("_AXE")) {
			if (name.startsWith("WOODEN") || name.startsWith("GOLDEN")) return 7.0;
			if (name.startsWith("STONE") || name.startsWith("IRON") || name.startsWith("DIAMOND")) return 9.0;
			if (name.startsWith("NETHERITE")) return 10.0;
		} else if (name.endsWith("_PICKAXE")) {
			if (name.startsWith("WOODEN") || name.startsWith("GOLDEN")) return 2.0;
			if (name.startsWith("STONE")) return 3.0;
			if (name.startsWith("IRON")) return 4.0;
			if (name.startsWith("DIAMOND")) return 5.0;
			if (name.startsWith("NETHERITE")) return 6.0;
		} else if (name.endsWith("_SHOVEL")) {
			if (name.startsWith("WOODEN") || name.startsWith("GOLDEN")) return 2.5;
			if (name.startsWith("STONE")) return 3.5;
			if (name.startsWith("IRON")) return 4.5;
			if (name.startsWith("DIAMOND")) return 5.5;
			if (name.startsWith("NETHERITE")) return 6.5;
		}
		return 1.0;
	}

	public void updateItemBuffs(@NotNull ItemStack item, int lvl) {
		if (lvl < 1 || lvl - 1 >= Constants.ENCHANT_MULTIPLIERS.size()) return;

		Material type = item.getType();
		String name = type.name();
		NamespacedKey modifierKey = KeyUtils.get("enchant_" + name.toLowerCase());

		item.editMeta(meta -> {
			keepDefaultModifiers(meta, type);
			Double multiplier = Constants.ENCHANT_MULTIPLIERS.get(lvl - 1);
			if (multiplier == null) multiplier = 1.0;

			// From the vanilla max each time, so re-applying on every level change never stacks.
			if (meta instanceof Damageable d) {
				d.setMaxDamage((int) Math.round(type.getMaxDurability() * getDurabilityMultiplier(type)));
			}

			if (name.endsWith("_SWORD") || name.endsWith("_AXE")) {
				double baseDamage = getBaseDamage(type);
				if (baseDamage <= 0) return;

				meta.removeAttributeModifier(Attribute.ATTACK_DAMAGE);

				AttributeModifier modifier = new AttributeModifier(
						modifierKey,
						baseDamage * (1 + (multiplier - 1) * WEAPON_BONUS_SCALE) * (1 + Transcendence.total(meta, TranscendOption.DAMAGE) / 100) - 1,
						AttributeModifier.Operation.ADD_NUMBER,
						EquipmentSlotGroup.MAINHAND
				);
				meta.addAttributeModifier(Attribute.ATTACK_DAMAGE, modifier);
				setTranscendPercent(meta, Attribute.ATTACK_SPEED, TranscendOption.ATTACK_SPEED, EquipmentSlotGroup.MAINHAND);
			}
			else if (name.endsWith("_PICKAXE") || name.endsWith("_SHOVEL")) {
				meta.removeAttributeModifier(Attribute.MINING_EFFICIENCY);
				double bonusMiningSpeed = (multiplier - 1.0) * 35.0 * (1 + Transcendence.total(meta, TranscendOption.MINING_SPEED) / 100);

				AttributeModifier modifier = new AttributeModifier(
						modifierKey,
						bonusMiningSpeed,
						AttributeModifier.Operation.ADD_NUMBER,
						EquipmentSlotGroup.MAINHAND
				);
				meta.addAttributeModifier(Attribute.MINING_EFFICIENCY, modifier);
			}
			else if (name.endsWith("_HELMET") || name.endsWith("_CHESTPLATE") || name.endsWith("_LEGGINGS") || name.endsWith("_BOOTS")) {
				double baseArmor = getBaseArmor(type);
				if (baseArmor <= 0) return;

				EquipmentSlotGroup slotGroup = getArmorSlotGroup(type);

				meta.removeAttributeModifier(Attribute.ARMOR);
				meta.removeAttributeModifier(Attribute.ARMOR_TOUGHNESS);
				meta.removeAttributeModifier(Attribute.MAX_HEALTH);

				meta.addAttributeModifier(Attribute.ARMOR, new AttributeModifier(
						modifierKey,
						baseArmor,
						AttributeModifier.Operation.ADD_NUMBER,
						slotGroup
				));

				double baseToughness = getBaseToughness(type);
				if (baseToughness > 0) {
					NamespacedKey toughnessKey = KeyUtils.get("enchant_toughness_" + name.toLowerCase());
					meta.addAttributeModifier(Attribute.ARMOR_TOUGHNESS, new AttributeModifier(
							toughnessKey,
							baseToughness,
							AttributeModifier.Operation.ADD_NUMBER,
							slotGroup
					));
				}

				double extraHealth = calculateArmorExtraHealth(type, lvl) + Transcendence.total(meta, TranscendOption.HEALTH);
				if (extraHealth > 0) {
					AttributeModifier healthModifier = new AttributeModifier(
							modifierKey,
							extraHealth,
							AttributeModifier.Operation.ADD_NUMBER,
							slotGroup
					);
					meta.addAttributeModifier(Attribute.MAX_HEALTH, healthModifier);
				}
				setTranscendPercent(meta, Attribute.MOVEMENT_SPEED, TranscendOption.MOVE_SPEED, slotGroup);
			}
		});
		Transcendence.render(item);
	}

	/** Replaces only its own modifier: the attribute may have others. */
	private static void setTranscendPercent(ItemMeta meta, Attribute attribute, TranscendOption option, EquipmentSlotGroup slot) {
		NamespacedKey modifierKey = KeyUtils.get("transcend_" + option.name().toLowerCase() + "_" + slot);
		var current = meta.getAttributeModifiers(attribute);
		if (current != null) for (var modifier : List.copyOf(current))
			if (modifier.getKey().equals(modifierKey)) meta.removeAttributeModifier(attribute, modifier);
		double percent = Transcendence.total(meta, option);
		if (percent > 0) meta.addAttributeModifier(attribute, new AttributeModifier(modifierKey, percent / 100, AttributeModifier.Operation.ADD_SCALAR, slot));
	}

	/**
	 * Setting any attribute modifier drops all the item's own, so this puts back those for attributes it has none of:
	 * a sword's attack speed, netherite's knockback resistance, a pickaxe's attack damage. The ones enhancement sets
	 * are removed and replaced afterwards.
	 */
	private static void keepDefaultModifiers(ItemMeta meta, Material type) {
		type.getDefaultAttributeModifiers().forEach((attribute, modifier) -> {
			var current = meta.getAttributeModifiers(attribute);
			if (current == null || current.isEmpty()) meta.addAttributeModifier(attribute, modifier);
		});
	}

	/** Brings enhanced gear made under older numbers (or before keepDefaultModifiers) up to the current stats; a no-op when already current. */
	public void refreshEnhancedStats(@Nullable ItemStack item) {
		if (item == null || item.isEmpty() || !isEnchantable(item)) return;
		Integer lvl = getEnchantLevel(item);
		if (lvl == null || lvl <= 0) return;
		ItemStack fresh = item.clone();
		updateItemBuffs(fresh, lvl);
		if (!fresh.isSimilar(item)) item.setItemMeta(fresh.getItemMeta());
	}

	/** Enhanced armor lasts 1.5x, enhanced tools and weapons 1.2x. */
	static double getDurabilityMultiplier(Material material) {
		String name = material.name();
		boolean armor = name.endsWith("_HELMET") || name.endsWith("_CHESTPLATE")
				|| name.endsWith("_LEGGINGS") || name.endsWith("_BOOTS");
		return armor ? 1.5 : 1.2;
	}

	private double getBaseToughness(Material material) {
		String name = material.name();
		if (name.startsWith("DIAMOND")) return 2.0;
		if (name.startsWith("NETHERITE")) return 3.0;
		return 0.0;
	}

    public void applyLevelChange(@NotNull ItemStack item, int newLvl) {
        editTag(item, newLvl);

        item.editMeta(meta -> {
            List<Component> lore = meta.lore();
            if (lore == null) lore = new ArrayList<>();

            Component starLore = getLore(newLvl);

            if (lore.isEmpty()) {
                lore.add(starLore);
            } else {
                lore.set(0, starLore);
            }
            meta.lore(lore);
        });
		updateItemBuffs(item, newLvl);
    }

    public ResultType enchant(Player p, @NotNull ItemStack item) {
        return enchant(p, item, false, false, 0.0);
    }

    public ResultType enchant(Player p, @Nullable ItemStack item, boolean preventBreak, boolean preventDowngrade, double bonusChance) {
        if (item == null || !isEnchantable(item)) return ResultType.FAIL;

        Integer currentLvl = getEnchantLevel(item);
        if (currentLvl == null || currentLvl >= 10) return ResultType.FAIL;

        double rand = Math.random() * 100.0;
        int nextLvl = currentLvl;
        ResultType result = ResultType.FAIL;

        EnchantChance chance = getChanceInfo(currentLvl);
        double finalSuccess = chance.success() + bonusChance;

        if (rand < finalSuccess) {
            nextLvl = currentLvl + 1;
            result = ResultType.SUCCEED;
        } else if (rand < finalSuccess + chance.fail()) {
            int targetLvl = currentLvl;
            if (currentLvl >= 9) targetLvl = currentLvl - 2;
            else if (currentLvl >= 4) targetLvl = currentLvl - 1;

            if (preventDowngrade && targetLvl != currentLvl) {
                var event = new EnchantDowngradePreventEvent(p, item, currentLvl);
                Bukkit.getPluginManager().callEvent(event);

                if (event.isCancelled()) {
                    nextLvl = targetLvl;
                }
            } else {
                nextLvl = targetLvl;
            }
        } else {
            if (preventBreak) {
                var preventEvent = new EnchantBrokenPreventedEvent(p, item, currentLvl);
                Bukkit.getPluginManager().callEvent(preventEvent);
                if (preventEvent.isCancelled()) result = ResultType.BREAK;
            } else {
                result = ResultType.BREAK;
            }
        }

        if (result != ResultType.BREAK && currentLvl != nextLvl) {
            applyLevelChange(item, nextLvl);
        }

        return result;
    }

    public void openInterface(Player p) {
        p.openInventory(new EnchantUserInterface(this, p).getInventory());
    }

	@Override
	public void init() {}

	public record EnchantChance(double success, double fail, double breakChance) {}

    public @NotNull EnchantChance getChanceInfo(int lvl) {
        return switch (lvl) {
            case 1 -> new EnchantChance(100.0, 0.0, 0.0);
            case 2 -> new EnchantChance(85.0, 15.0, 0.0);
            case 3 -> new EnchantChance(70.0, 30.0, 0.0);
            case 4 -> new EnchantChance(55.0, 45.0, 0.0);
            case 5 -> new EnchantChance(40.0, 60.0, 0.0);
            case 6 -> new EnchantChance(30.0, 69.0, 1.0);
            case 7 -> new EnchantChance(20.0, 78.0, 2.0);
            case 8 -> new EnchantChance(12.0, 85.0, 3.0);
            case 9 -> new EnchantChance(5.0, 90.0, 5.0);
            default -> new EnchantChance(0.0, 0.0, 0.0);
        };
    }
}
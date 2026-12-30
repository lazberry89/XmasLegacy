package org.lazberry.xmasenchants;

import io.papermc.paper.plugin.bootstrap.BootstrapContext;
import io.papermc.paper.plugin.bootstrap.PluginBootstrap;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.TypedKey;
import io.papermc.paper.registry.event.RegistryEvents;
import io.papermc.paper.registry.keys.DamageTypeKeys;
import io.papermc.paper.registry.keys.tags.DamageTypeTagKeys;
import io.papermc.paper.tag.TagEntry;
import net.kyori.adventure.key.Key;
import org.bukkit.damage.DamageEffect;
import org.bukkit.damage.DamageScaling;
import org.bukkit.damage.DamageType;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmasenchants.enchants.Bleeding;
import org.lazberry.xmasenchants.enchants.Collapse;
import org.lazberry.xmasenchants.enchants.MagicProtection;
import org.lazberry.xmasenchants.enchants.Slaughter;
import org.lazberry.xmasenchants.enchants.Vitality;
import org.lazberry.xmasenchants.enchants.Warmth;
import org.lazberry.xmasenchants.enchants.XmasEnchants;

import java.util.List;
import java.util.Set;

// The only bootstrapper paper-plugin.yml runs: add every new enchantment to ALL.
@SuppressWarnings("UnstableApiUsage")
public class XmasEnchantsBootstrap implements PluginBootstrap {
	private static final List<XmasEnchants> ALL = List.of(
			new Bleeding(),
			new Warmth(),
			new Collapse(),
			new MagicProtection(),
			new Slaughter(),
			new Vitality()
	);
	/** What a Slaughter axe deals instead of the vanilla melee types. XmasLegacy puts it on the axes. */
	private static final TypedKey<@NotNull DamageType> SLAUGHTER_DAMAGE =
			DamageTypeKeys.create(Key.key("xmaslegacy", "slaughter"));
	/** XmasLegacy's icing hit at 0. Vanilla's freeze in all but the name: powder snow's freezing stays minecraft:freeze. */
	private static final TypedKey<@NotNull DamageType> FROST_CURSE =
			DamageTypeKeys.create(Key.key("xmaslegacy", "frost_curse"));

	@Override
	public void bootstrap(@NotNull BootstrapContext ctx) {
		var lifecycle = ctx.getLifecycleManager();

		lifecycle.registerEventHandler(RegistryEvents.ENCHANTMENT.compose().newHandler(e -> {
			for (var x : ALL) e.registry().register(x.key(), b -> x.define(b, e));
		}));

		lifecycle.registerEventHandler(LifecycleEvents.TAGS.preFlatten(RegistryKey.ENCHANTMENT), e -> {
			for (var x : ALL)
				for (var tag : x.tags())
					e.registrar().addToTag(tag, Set.of(TagEntry.valueEntry(x.key())));
		});

		// Same numbers as vanilla's player_attack and mob_attack: only the type differs, not the damage.
		// "player" keeps vanilla's translated text wherever XmasLegacy does not write its own, such as a pet's death.
		lifecycle.registerEventHandler(RegistryEvents.DAMAGE_TYPE.compose().newHandler(e ->
				e.registry().register(SLAUGHTER_DAMAGE, b -> b.messageId("player")
						.exhaustion(0.1f)
						.damageScaling(DamageScaling.WHEN_CAUSED_BY_LIVING_NON_PLAYER))));
		lifecycle.registerEventHandler(RegistryEvents.DAMAGE_TYPE.compose().newHandler(e ->
				e.registry().register(FROST_CURSE, b -> b.messageId("freeze")
						.exhaustion(0)
						.damageEffect(DamageEffect.FREEZING)
						.damageScaling(DamageScaling.WHEN_CAUSED_BY_LIVING_NON_PLAYER))));

		lifecycle.registerEventHandler(LifecycleEvents.TAGS.preFlatten(RegistryKey.DAMAGE_TYPE), e -> {
			e.registrar().addToTag(DamageTypeTagKeys.IS_PLAYER_ATTACK, Set.of(TagEntry.valueEntry(SLAUGHTER_DAMAGE)));
			for (var tag : List.of(DamageTypeTagKeys.IS_FREEZING, DamageTypeTagKeys.BYPASSES_ARMOR, DamageTypeTagKeys.BYPASSES_WOLF_ARMOR,
					DamageTypeTagKeys.NO_KNOCKBACK, DamageTypeTagKeys.PANIC_ENVIRONMENTAL_CAUSES)) // freeze's tags
				e.registrar().addToTag(tag, Set.of(TagEntry.valueEntry(FROST_CURSE)));
		});

		// The frozen mist biome. Without it XmasLegacy keeps the wilderness shut, so the enchantments must not fall with it.
		lifecycle.registerEventHandler(LifecycleEvents.DATAPACK_DISCOVERY, e -> {
			try {
				e.registrar().discoverPack(getClass().getResource("/frozen_mist_pack").toURI(), "frozen_mist");
			} catch (Exception ex) {
				ctx.getLogger().error("Could not add the frozen mist biome pack", ex);
			}
		});
	}
}

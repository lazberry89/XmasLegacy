package org.lazberry.xmasenchants;

import io.papermc.paper.plugin.bootstrap.BootstrapContext;
import io.papermc.paper.plugin.bootstrap.PluginBootstrap;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.event.RegistryEvents;
import io.papermc.paper.tag.TagEntry;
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

package org.lazberry.xmaslegacy.icing;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import net.kyori.adventure.key.Key;
import org.bukkit.damage.DamageType;
import org.jetbrains.annotations.Nullable;

/** Icing's hit at 0. Its own class so IcingSystem loads without a server, as its tests do. */
public final class FrostCurse {
	/** Registered by XmasEnchants; null when it is not installed. */
	public static final @Nullable DamageType TYPE = RegistryAccess.registryAccess()
			.getRegistry(RegistryKey.DAMAGE_TYPE).get(Key.key("xmaslegacy", "frost_curse"));

	private FrostCurse() {
	}
}

package org.lazberry.voidgen;

import org.bukkit.generator.ChunkGenerator;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Gives an empty world: every generation step of {@link ChunkGenerator} is off by default. Wild uses it for the shop. */
public final class VoidGen extends JavaPlugin {
	@Override
	public @NotNull ChunkGenerator getDefaultWorldGenerator(@NotNull String worldName, @Nullable String id) {
		return new ChunkGenerator() {};
	}
}

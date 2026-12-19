package org.lazberry.xmaslegacy.wild.frozen;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.keys.tags.BiomeTagKeys;
import org.bukkit.block.Biome;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.WorldInfo;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.List;

/** The vanilla biomes, with the frozen mist laid over them where {@link FrozenMist} says so. For one world only. */
public class FrozenMistBiomes extends BiomeProvider {
	private static final int ABOVE_CAVES = 300;

	private final Biome mist;
	private final ThreadLocal<Columns> last = ThreadLocal.withInitial(Columns::new);
	private volatile BiomeProvider vanilla;

	public FrozenMistBiomes(@NotNull Biome mist) {
		this.mist = mist;
	}

	@Override
	public @NotNull Biome getBiome(@NotNull WorldInfo world, int x, int y, int z) {
		if (FrozenMist.covers(world.getSeed(), x, z) && replaceable(surface(world, x, z))
				&& (y >= 0 || replaceable(vanilla(world).getBiome(world, x, y, z)))) return mist; // below 0: the deep dark
		return vanilla(world).getBiome(world, x, y, z);
	}

	private static boolean replaceable(Biome biome) {
		return FrozenMist.replaceable(biome.getKey().getKey());
	}

	/** Asking vanilla is slow (17 ms for all of a chunk) and a chunk is asked height by height, so the last chunk's 16 columns are kept. */
	private Biome surface(WorldInfo world, int x, int z) {
		Columns columns = last.get();
		long chunk = (long) (x >> 4) << 32 | (z >> 4) & 0xFFFFFFFFL;
		if (columns.chunk != chunk) {
			columns.chunk = chunk;
			Arrays.fill(columns.surface, null);
		}
		int i = (x >> 2 & 3) << 2 | z >> 2 & 3;
		if (columns.surface[i] == null) columns.surface[i] = vanilla(world).getBiome(world, x, ABOVE_CAVES, z);
		return columns.surface[i];
	}

	private static final class Columns {
		private long chunk = Long.MIN_VALUE;
		private final Biome[] surface = new Biome[16];
	}

	/** Asked while the world is still being built, before its vanilla biomes can be. The data pack puts the mist in this tag too. */
	@Override
	public @NotNull List<Biome> getBiomes(@NotNull WorldInfo world) {
		var registry = RegistryAccess.registryAccess().getRegistry(RegistryKey.BIOME);
		return List.copyOf(registry.getTag(BiomeTagKeys.IS_OVERWORLD).resolve(registry));
	}

	/** Kept, because every call to the world builds a new one. Two threads making it at once only waste one. */
	private BiomeProvider vanilla(WorldInfo world) {
		BiomeProvider made = vanilla;
		if (made == null) vanilla = made = world.vanillaBiomeProvider();
		return made;
	}
}

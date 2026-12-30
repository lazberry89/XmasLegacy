package org.lazberry.xmaslegacy.open;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServerResetterLandTest {
	@Test
	void onlyTheSeedAndTheBorderStay(@TempDir Path dir) throws IOException {
		Path world = dir.resolve("wild"), backup = dir.resolve("backup/worlds/wild");
		String[] kept = {"level.dat", "uid.dat", "paper-world.yml", "data/world_border.dat"};
		String[] moved = {"region/r.0.0.mca", "entities/r.0.0.mca", "poi/r.0.0.mca", "data/chunks.dat", "customcrops/a", "session.lock"};
		for (String[] files : new String[][]{kept, moved})
			for (String file : files) {
				Files.createDirectories(world.resolve(file).getParent());
				Files.writeString(world.resolve(file), file);
			}

		ServerResetter.moveLand(world.toFile(), backup.toFile());

		for (String file : kept) assertTrue(Files.exists(world.resolve(file)), file);
		for (String file : moved) {
			assertFalse(Files.exists(world.resolve(file)), file);
			assertTrue(Files.exists(backup.resolve(file)), file);
		}
	}

	/** Users keep their data, so the new land needs a new id; the shop and the old bags stay. */
	@Test
	void theLandAloneTakesItsIdAndItsPlacesAlong(@TempDir Path dir) throws IOException {
		Path data = dir.resolve("wild/plugins/XmasLegacy"), server = dir.resolve("wild"), backup = dir.resolve("backup");
		String[] kept = {"wild/level.dat", "wild/data/world_border.dat", "world/uid.dat", "world/region/r.0.0.mca", "world_nether/level.dat", "plugins/XmasLegacy/bags.yml"};
		String[] moved = {"wild/uid.dat", "wild/region/r.0.0.mca", "world_nether/DIM-1/region/r.0.0.mca",
				"world_the_end/level.dat", "world_the_end/DIM1/region/r.0.0.mca", "plugins/XmasLegacy/regions.yml", "plugins/XmasLegacy/death_box.yml"};
		for (String[] files : new String[][]{kept, moved})
			for (String file : files) {
				Files.createDirectories(server.resolve(file).getParent());
				Files.writeString(server.resolve(file), file);
			}

		ServerResetter.resetLand(server.toFile(), data.toFile(), backup.toFile());

		for (String file : kept) assertTrue(Files.exists(server.resolve(file)), file);
		for (String file : moved) assertFalse(Files.exists(server.resolve(file)), file);
		assertTrue(Files.exists(backup.resolve("worlds/wild/uid.dat")));
		assertTrue(Files.exists(backup.resolve("worlds/world_the_end/level.dat")));
		assertTrue(Files.exists(backup.resolve("XmasLegacy/regions.yml")));
	}

	@Test
	void aMissingWorldIsFine(@TempDir Path dir) throws IOException {
		ServerResetter.moveLand(dir.resolve("none").toFile(), dir.resolve("backup").toFile());
	}
}

package org.lazberry.xmaslegacy.rank.board;

import org.bukkit.Location;
import org.bukkit.block.BlockFace;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RankBoardMountTest {
	private static void check(Location l, double x, double y, double z, float yaw, float pitch) {
		assertEquals(x, l.getX(), 1e-6);
		assertEquals(y, l.getY(), 1e-6);
		assertEquals(z, l.getZ(), 1e-6);
		assertEquals(yaw, (l.getYaw() + 360) % 360, 1e-3);
		assertEquals(pitch, l.getPitch(), 1e-3);
	}

	@Test
	void sitsJustOutsideTheFaceLookingOutward() {
		// Block (-3, 64, 7), every face.
		check(RankBoard.mount(null, new Vector(-2.8, 64.3, 8), BlockFace.SOUTH, BlockFace.NORTH), -2.5, 64, 8.02, 0, 0);
		check(RankBoard.mount(null, new Vector(-2.8, 64.3, 7), BlockFace.NORTH, BlockFace.SOUTH), -2.5, 64, 6.98, 180, 0);
		check(RankBoard.mount(null, new Vector(-2, 64.3, 7.9), BlockFace.EAST, BlockFace.WEST), -1.98, 64, 7.5, 270, 0);
		check(RankBoard.mount(null, new Vector(-3, 64.3, 7.9), BlockFace.WEST, BlockFace.EAST), -3.02, 64, 7.5, 90, 0);
		check(RankBoard.mount(null, new Vector(-2.8, 65, 7.1), BlockFace.UP, BlockFace.NORTH), -2.5, 65.02, 7.5, 0, -90);
		check(RankBoard.mount(null, new Vector(-2.8, 64, 7.1), BlockFace.DOWN, BlockFace.EAST), -2.5, 63.98, 7.5, 90, 90);
	}
}

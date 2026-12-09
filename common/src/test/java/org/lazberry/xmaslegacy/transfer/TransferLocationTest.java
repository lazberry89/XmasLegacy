package org.lazberry.xmaslegacy.transfer;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TransferLocationTest {
	@Test
	void roundTrips() {
		var loc = new TransferLocation("world_nether", -12.5, 64, 1e7, 90.5f, -30f);
		assertEquals(loc, TransferLocation.deserialize(loc.serialize()));
	}

	@Test
	void rejectsBrokenValues() {
		assertNull(TransferLocation.deserialize(null));
		assertNull(TransferLocation.deserialize("world,1,2"));
		assertNull(TransferLocation.deserialize("world,a,2,3,0,0"));
	}
}

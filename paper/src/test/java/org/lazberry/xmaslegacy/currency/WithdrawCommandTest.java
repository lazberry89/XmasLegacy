package org.lazberry.xmaslegacy.currency;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WithdrawCommandTest {
	@Test
	void onlyRealAmounts() {
		assertEquals(12000, WithdrawCommand.parse("12,000"));
		for (String bad : new String[]{"-5", "0", "", "만원", "1.5", "2147483648", "99999999999"}) assertEquals(0, WithdrawCommand.parse(bad), bad);
	}
}

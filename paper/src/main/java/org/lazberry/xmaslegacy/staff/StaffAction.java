package org.lazberry.xmaslegacy.staff;

import lombok.Getter;
import org.jetbrains.annotations.NotNull;

/** What a right click with the god staff does, in the order the swap-hands key goes through. */
@Getter
public enum StaffAction {
	INVENTORY("&a인벤토리"),
	BAG("&6가방"),
	ENDER_CHEST("&5엔더상자"),
	SIN("&e벌점"),
	LEASH("&b목줄"),
	KICK("&c추방"),
	BAN("&4밴");

	private final String kor;

	StaffAction(String kor) {
		this.kor = kor;
	}

	public @NotNull StaffAction next() {
		return values()[(ordinal() + 1) % values().length];
	}
}

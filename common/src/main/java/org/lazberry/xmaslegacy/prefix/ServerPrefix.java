package org.lazberry.xmaslegacy.prefix;

import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public interface ServerPrefix {
	@NotNull Component prefix();
	int ordinal();
	@NotNull String name();

	static ServerPrefix parse(String name, ServerPrefix def) {
		try {return Tier.valueOf(name);} catch (IllegalArgumentException ignored) {}
		try {return RoleMastery.valueOf(name);} catch (IllegalArgumentException ignored) {}
		try {return MissionPrefix.valueOf(name);} catch (IllegalArgumentException ignored) {}
		return def;
	}

	static ServerPrefix[] values() {
		var tier = Tier.values();
		var mastery = RoleMastery.values();
		var mission = MissionPrefix.values();

		ServerPrefix[] merged = new ServerPrefix[tier.length + mastery.length + mission.length];
		int pos = 0;
		for (ServerPrefix[] arr : List.of(tier, mastery, mission)) {
			System.arraycopy(arr, 0, merged, pos, arr.length);
			pos += arr.length;
		}
		return merged;
	}
}

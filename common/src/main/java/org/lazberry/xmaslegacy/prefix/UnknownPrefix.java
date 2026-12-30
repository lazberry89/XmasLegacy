package org.lazberry.xmaslegacy.prefix;

import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

/**
 * A title this jar does not have, saved by a server running a newer one. Kept under its name, so the newer server finds
 * it again: turned into VISITOR it was lost and granted a second time.
 */
public record UnknownPrefix(@NotNull String name) implements ServerPrefix {
	@Override
	public @NotNull Component prefix() {
		return Component.text(name);
	}

	@Override
	public int ordinal() {
		return -1;
	}
}

package org.lazberry.xmaslegacy.alias;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.user.User;
import org.lazberry.xmaslegacy.user.UserManager;

/** %xmaslegacy_name%: the alias, else the Minecraft name. TAB uses it as the tab list name. Registered only when PlaceholderAPI is on. */
final class AliasPlaceholder extends PlaceholderExpansion {
	private final UserManager um;

	AliasPlaceholder(UserManager um) {
		this.um = um;
	}

	@Override
	public @NotNull String getIdentifier() {
		return "xmaslegacy";
	}

	@Override
	public @NotNull String getAuthor() {
		return "lazberry";
	}

	@Override
	public @NotNull String getVersion() {
		return "1.0";
	}

	@Override
	public boolean persist() {
		return true;
	}

	@Override
	public @Nullable String onRequest(OfflinePlayer player, @NotNull String params) {
		if (player == null || !params.equalsIgnoreCase("name")) return null;
		User user = um.getUser(player.getUniqueId());
		return user != null ? user.getDisplayName() : player.getName();
	}
}

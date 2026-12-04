package org.lazberry.xmaslegacy.user.database;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.user.User;

import java.util.UUID;

public interface UserRepository {
	@Nullable User loadUser(@NotNull UUID uuid);

	void saveUser(@NotNull User user);

	int getRank(@NotNull UUID uuid);

	boolean exist(@NotNull UUID uuid);
}

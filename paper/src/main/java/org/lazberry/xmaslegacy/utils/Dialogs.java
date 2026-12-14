package org.lazberry.xmaslegacy.utils;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.dialog.DialogResponseView;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.text.event.ClickCallback;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.XmasLegacy;

import java.time.Duration;
import java.util.function.Consumer;

/** Shared bits for vanilla dialog windows (1.21.6+ Java clients). */
public final class Dialogs {
	private static final ClickCallback.Options ONCE = ClickCallback.Options.builder().uses(1).lifetime(Duration.ofMinutes(10)).build();

	private Dialogs() {}

	/** A button action run on the main thread, only if the player is still online (callbacks may come off it). */
	public static @NotNull DialogAction onClick(@NotNull Player p, @NotNull Consumer<DialogResponseView> task) {
		return DialogAction.customClick((view, audience) -> Bukkit.getScheduler().runTask(XmasLegacy.getInstance(), () -> {
			if (p.isOnline()) task.accept(view);
		}), ONCE);
	}

	/** Closes on any click; a button that leads on shows the next dialog itself. */
	public static @NotNull DialogBase.Builder base(@NotNull net.kyori.adventure.text.Component title) {
		return DialogBase.builder(title)
				.canCloseWithEscape(true)
				.afterAction(DialogBase.DialogAfterAction.CLOSE);
	}

	public static void show(@NotNull Player p, @NotNull DialogBase base, @NotNull DialogType type) {
		p.closeInventory();
		p.showDialog(Dialog.create(factory -> factory.empty().base(base).type(type)));
	}
}

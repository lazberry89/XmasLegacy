package org.lazberry.xmaslegacy.region.screen;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.action.DialogActionCallback;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.text.event.ClickCallback;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.region.Region;
import org.lazberry.xmaslegacy.region.RegionManager;
import org.lazberry.xmaslegacy.settings.Alert;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.Perms;

import java.time.Duration;
import java.util.List;

/** Yes/no window for deleting a region; Java clients only, Bedrock keeps {@link RegionDeleteInterface}. */
public final class RegionDeleteDialog {
	private static final ClickCallback.Options ONCE = ClickCallback.Options.builder().uses(1).lifetime(Duration.ofMinutes(5)).build();

	private RegionDeleteDialog() {}

	/** @param back reopens the setting window when the player chooses not to delete */
	public static void open(@NotNull Player p, @NotNull Region region, @NotNull RegionManager rm, @NotNull Runnable back) {
		String world = region.getWorld() != null ? region.getWorld().getName() : "unknown";
		var body = DialogBody.plainMessage(ColorUtils.chat(
				"&f구역 &6" + region.getId() + " &7(" + world + " " + region.getChunkX() + ", " + region.getChunkZ() + ")"
						+ "&f을(를) 삭제합니다.\n\n"
						+ "&c삭제한 구역은 되돌릴 수 없습니다.\n"
						+ "&c온기 구독도 함께 사라지며, 배상이나 환불은 없습니다."));

		var delete = ActionButton.builder(ColorUtils.chat("&f삭제하기"))
				.action(onMain(() -> {
					if (!p.isOnline()) return;
					// The window may have stayed open while the region changed hands or was already deleted.
					if (rm.getRegion(region.getId()) == null) {
						InfoUtils.error(p, "이미 삭제된 구역입니다.");
						return;
					}
					if (!Perms.admin(p, "region") && !region.getOwner().equals(p.getUniqueId())) {
						p.sendMessage(ColorUtils.chat(Alert.RED + " 권한이 없습니다!"));
						return;
					}
					rm.removeRegion(region);
					p.playSound(p, Sound.BLOCK_GLASS_BREAK, 1.0f, 1.4f);
					p.sendMessage(ColorUtils.chat(Alert.YELLOW + " 구역을 삭제했습니다. &6ID: " + region.getId()));
				}))
				.build();
		var cancel = ActionButton.builder(ColorUtils.chat("&f돌아가기"))
				.action(onMain(() -> {
					if (!p.isOnline() || rm.getRegion(region.getId()) == null) return;
					back.run();
					p.playSound(p, Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f);
				}))
				.build();

		p.closeInventory();
		p.showDialog(Dialog.create(factory -> factory.empty()
				.base(DialogBase.builder(ColorUtils.chat("&c&l구역 삭제"))
						.body(List.of(body))
						.canCloseWithEscape(true)
						.build())
				.type(DialogType.confirmation(delete, cancel))));
	}

	/** Callbacks may come off the main thread. */
	private static DialogAction onMain(@NotNull Runnable task) {
		DialogActionCallback callback = (view, audience) -> Bukkit.getScheduler().runTask(XmasLegacy.getInstance(), task);
		return DialogAction.customClick(callback, ONCE);
	}
}

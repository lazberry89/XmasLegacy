package org.lazberry.xmaslegacy.magic;

import org.lazberry.xmaslegacy.utils.ServerUtils;

import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.inventory.EquipmentSlot;
import org.geysermc.cumulus.form.SimpleForm;
import org.geysermc.floodgate.api.FloodgateApi;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.location.DestinationType;
import org.lazberry.xmaslegacy.location.SpawnRepository;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.Dialogs;
import org.lazberry.xmaslegacy.utils.FloodgateUtils;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.KeyUtils;
import org.lazberry.xmaslegacy.utils.ServerTransfer;
import org.lazberry.xmaslegacy.wild.WildWorlds;

import java.util.List;
import java.util.function.Consumer;

@Components.Include(type = {ServerType.MAIN, ServerType.WILD})
public class BookListener implements Listener {
	private static final String QUESTION = "어디로 이동할까요?";

	private final SpawnRepository repository;

	@Inject
	public BookListener(SpawnRepository repository) {
		this.repository = repository;
	}

	@EventHandler
	public void onBookClick(PlayerInteractEntityEvent e) {
		if (e.getHand() != EquipmentSlot.HAND) return; // once per hand otherwise
		if (!KeyUtils.hasKey(e.getRightClicked(), MagicBook.key)) return;

		var player = e.getPlayer();
		if (ServerUtils.is(ServerType.WILD)) choose(player, "야생", this::moveToWilderness, "메인", this::moveToMain);
		else choose(player, "야생서버", this::moveToWild, "항구", this::moveToPort);
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void onLeaveWilderness(PlayerTeleportEvent e) {
		Location from = e.getFrom();
		if (!from.getWorld().getName().equals(WildWorlds.WILDERNESS) || from.getWorld().equals(e.getTo().getWorld())) return;
		e.getPlayer().getPersistentDataContainer().set(lastSpot(from.getWorld()), PersistentDataType.LIST.doubles(),
				List.of(from.getX(), from.getY(), from.getZ(), (double) from.getYaw(), (double) from.getPitch()));
	}

	/** Holds x, y, z, yaw, pitch where the player last left this land. A regenerated land has a new id: old spots may be inside a hill there. */
	private static NamespacedKey lastSpot(World wilderness) {
		return KeyUtils.get("last_wilderness_" + wilderness.getUID());
	}

	private void choose(Player player, String first, Consumer<Player> onFirst, String second, Consumer<Player> onSecond) {
		if (FloodgateUtils.isFloodgate(player)) openForm(player, first, onFirst, second, onSecond);
		else openDialog(player, first, onFirst, second, onSecond);
	}

	private void openDialog(Player player, String first, Consumer<Player> onFirst, String second, Consumer<Player> onSecond) {
		var a = ActionButton.builder(ColorUtils.chat("&a" + first))
				.action(Dialogs.onClick(player, view -> onFirst.accept(player)))
				.build();
		var b = ActionButton.builder(ColorUtils.chat("&b" + second))
				.action(Dialogs.onClick(player, view -> onSecond.accept(player)))
				.build();
		// Not confirmation(): there Esc runs the second button, which would teleport.
		Dialogs.show(player, Dialogs.base(ColorUtils.chat("&c&l이동"))
				.body(List.of(DialogBody.plainMessage(ColorUtils.chat("&f" + QUESTION))))
				.build(), DialogType.multiAction(List.of(a, b), null, 2));
	}

	private void openForm(Player player, String first, Consumer<Player> onFirst, String second, Consumer<Player> onSecond) {
		FloodgateApi.getInstance().sendForm(player.getUniqueId(), SimpleForm.builder()
				.title("§c§l이동")
				.content(QUESTION)
				.button(first)
				.button(second)
				.validResultHandler(response -> Bukkit.getScheduler().runTask(XmasLegacy.getInstance(), () -> {
					if (!player.isOnline()) return;
					if (response.clickedButtonId() == 0) onFirst.accept(player);
					else onSecond.accept(player);
				}))
				.build());
	}

	private void moveToWild(Player player) {
		InfoUtils.info(player, "야생서버로 이동합니다..");
		if (!ServerTransfer.transfer(ServerType.WILD, player)) InfoUtils.error(player, "서버 이동에 실패하였습니다.");
	}

	private void moveToMain(Player player) {
		InfoUtils.info(player, "메인서버(크리아 마을)로 이동합니다..");
		if (!ServerTransfer.transfer(ServerType.MAIN, player)) InfoUtils.error(player, "서버 이동에 실패하였습니다.");
	}

	private void moveToWilderness(Player player) {
		World world = Bukkit.getWorld(WildWorlds.WILDERNESS);
		if (world == null) {
			InfoUtils.error(player, "야생 월드를 찾을 수 없습니다. 관리자에게 문의해주세요.");
			return;
		}
		List<Double> last = player.getPersistentDataContainer().get(lastSpot(world), PersistentDataType.LIST.doubles());
		Location to = last == null || last.size() != 5 ? world.getSpawnLocation()
				: new Location(world, last.get(0), last.get(1), last.get(2), last.get(3).floatValue(), last.get(4).floatValue());
		ServerTransfer.dramaticTeleport(player, to);
	}

	private void moveToPort(Player player) {
		Location destination = repository.get(DestinationType.PORT).getSpawn();
		if (destination == null) {
			InfoUtils.error(player, "위치가 설정되지 않았습니다. 관리자에게 문의해주세요.");
			return;
		}
		ServerTransfer.dramaticTeleport(player, destination);
	}
}

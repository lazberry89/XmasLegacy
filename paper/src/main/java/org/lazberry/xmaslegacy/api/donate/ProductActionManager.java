package org.lazberry.xmaslegacy.api.donate;

import org.lazberry.xmaslegacy.prefix.MissionPrefix;
import org.lazberry.xmaslegacy.prefix.PrefixHandler;
import org.bukkit.entity.Player;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.api.ProductRecordManager;
import org.lazberry.xmaslegacy.api.ProductType;
import org.lazberry.xmaslegacy.api.donate.action.GachaBoxAction;
import org.lazberry.xmaslegacy.api.donate.action.ProvideAction;
import org.lazberry.xmaslegacy.api.donate.action.StarterPackAction;
import org.lazberry.xmaslegacy.api.donate.action.SupporterAction;
import org.lazberry.xmaslegacy.gacha.BundleType;
import org.lazberry.xmaslegacy.gacha.GachaManager;
import org.lazberry.xmaslegacy.prefix.PrefixManager;
import org.lazberry.xmaslegacy.framework.Initiator;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;

import java.util.EnumMap;
import java.util.Map;

@Slf4j
@Components.Exclude(type = ServerType.LOBBY)
public class ProductActionManager implements Initiator {
	private final Map<ProductType, ProvideAction> typeActions = new EnumMap<>(ProductType.class);
	private final XmasLegacy plugin;
	private final ProductRecordManager recordManager;
	private final PrefixManager prefixes;

	@Inject
	public ProductActionManager(XmasLegacy plugin, ProductRecordManager recordManager, PrefixManager prefixes, GachaManager gm) {
		this.plugin = plugin;
		this.recordManager = recordManager;
		this.prefixes = prefixes;
		typeActions.put(ProductType.STARTER_PACK, new StarterPackAction(plugin));
		typeActions.put(ProductType.SUPPORTER, new SupporterAction(prefixes));
		typeActions.put(ProductType.GACHA_BOXES, new GachaBoxAction(gm, 10, BundleType.CHROMATIC_BOX));
		typeActions.put(ProductType.HIGHEND_GACHA_SET, new GachaBoxAction(gm, 5, BundleType.CHROMATIC_BOX, BundleType.CHROMATIC_CHEST));
		typeActions.put(ProductType.TOOL_SKIN_BUNDLE, new GachaBoxAction(gm, 1, BundleType.EQUIPMENT_SKIN));
	}

	@Override
	public void init() {

	}

	/**
	 * Grants the purchase with this purchase number, if its receiver is online on this server.
	 * Safe to call from any thread. Otherwise, the purchase simply stays ungranted.
	 */
	public void grantProduct(long id) {
		recordManager.find(id).thenAccept(product -> {
			if (product == null) {
				log.warn("Web product {} not found in Redis or DB, or already granted. Skipped.", id);
				return;
			}

			var action = typeActions.get(product.getProduct());
			if (action == null) {
				log.warn("No grant action for {} (id: {}). Left ungranted.", product.getProduct(), id);
				return;
			}

			// Every paper server gets the signal, so check the player is here BEFORE claiming.
			Bukkit.getScheduler().runTask(plugin, () -> {
				if (Bukkit.getPlayer(product.getReceiver()) == null) {
					// Normal for every server the player isn't on; the purchase stays pending.
					log.info("Web product {} waits: receiver {} is not on this server.", id, product.getReceiver());
					return;
				}

				recordManager.markAsGranted(product).thenAccept(claimed -> {
					if (!claimed) {
						log.info("Web product {} was already marked granted in DB. Skipped.", id);
						return;
					}

					Bukkit.getScheduler().runTask(plugin, () -> {
						var player = Bukkit.getPlayer(product.getReceiver());
						if (player == null) {
							// Left during the claim: give the purchase back instead of losing it.
							recordManager.revertGrant(product);
							return;
						}
						try {
							action.grantProduct(player);
							log.info("Granted web product. (id: {}, receiver: {}, type: {})",
									id, product.getReceiver(), product.getProduct());
							grantDonorTitles(player);
						} catch (Exception e) {
							// TODO: recover purchases marked granted in the database whose reward was never given.
							log.error("Web product marked granted but reward failed! (id: {}, receiver: {}, type: {})",
									id, product.getReceiver(), product.getProduct(), e);
						}
					});
				}).exceptionally(ex -> {
					log.error("Failed to claim web product {}.", id, ex);
					return null;
				});
			});
		}).exceptionally(ex -> {
			log.error("Failed to look up web product {}.", id, ex);
			return null;
		});
	}

	/** VIP after the first purchase, V_VIP after the fifth (MissionPrefix descriptions promise these). */
	private void grantDonorTitles(Player player) {
		recordManager.countGranted(player.getUniqueId()).thenAccept(count -> Bukkit.getScheduler().runTask(plugin, () -> {
			if (!player.isOnline()) return; // checked again on their next purchase
			if (count >= 1 && !prefixes.has(player, MissionPrefix.VIP) && prefixes.add(player, MissionPrefix.VIP))
				PrefixHandler.sendAlertEffect(player, MissionPrefix.VIP);
			if (count >= 5 && !prefixes.has(player, MissionPrefix.V_VIP) && prefixes.add(player, MissionPrefix.V_VIP))
				PrefixHandler.sendAlertEffect(player, MissionPrefix.V_VIP);
		})).exceptionally(ex -> {
			log.error("Failed to count purchases of {} for the VIP titles.", player.getName(), ex);
			return null;
		});
	}

	@Override
	public void close() {
		typeActions.clear();
	}
}

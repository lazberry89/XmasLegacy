package org.lazberry.xmaslegacy.stock;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lazberry.xmaslegacy.casino.shop.CoinSales;
import org.lazberry.xmaslegacy.stock.shop.StockShopManager;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Task;
import org.lazberry.xmaslegacy.plugin.Tasks;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.stock.display.StockDisplayManager;

@Task
@Slf4j
@Components.Include(type = ServerType.MAIN)
public class StockMarketTask implements Tasks {
	private final StockManager sm;
	private final StockConfig sc;
	private final StockDisplayManager sdm;
	private final StockShopManager ssm;
	private final CoinSales coinSales;
	private @Nullable BukkitTask task;
	private @Getter boolean isOpen = false;
	private boolean worldMissingLogged = false;

	@Inject
	public StockMarketTask(StockManager sm, StockConfig sc, StockDisplayManager sdm, StockShopManager ssm, CoinSales coinSales) {
		this.sm = sm;
        this.sc = sc;
		this.sdm = sdm;
		this.ssm = ssm;
		this.coinSales = coinSales;
	}

	@Override
	public void startTask(@NotNull XmasLegacy plugin) {
		this.task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
			if (sm.getWorld() == null) sm.setWorld(sc.getTargetWorldName()); // it may load after this plugin
			World world = sm.getWorld();
			if (world == null) {
			    if (!worldMissingLogged) log.error("Stock market world '{}' is not loaded. Waiting for it.", sc.getTargetWorldName());
			    worldMissingLogged = true;
			    return;
			}

			long currentTime = world.getTime();

			if (currentTime >= sc.getMinimumStartTime() && currentTime < sc.getMaximumStartTime()) {
				sm.updateAllPrices();
				// Opening applies everything announced while closed. After that each news gets a random moment
				// before closing: this chance per update makes all of them equally likely.
				long updatesLeft = Math.max(1, (sc.getMaximumStartTime() - currentTime) / Math.max(1, sc.getSchedulerInterval()));
				boolean newsApplied = sm.applyNews(isOpen ? 1.0 / updatesLeft : 1.0);
				sdm.updateAll();
				ssm.updateShop();
				ssm.updateSelectionInv();
				if (newsApplied && isOpen) sc.saveStocks();
				if (!isOpen) {
					isOpen = true;
					sm.setOpen(true);
					sc.saveStocks().whenComplete((v, e) -> {
						if (e == null) log.info("Stock info successfully saved in Scheduler.");
						else log.error("Failed to save info in Scheduler.", e);
					});

					String hoursNotice = " &7(" + sc.getOperatingHoursFormatted() + ")";
					Bukkit.broadcast(sm.icon().append(ColorUtils.chat(" &a주식 시장이 &a개장&f되었습니다! 주가가 새로 갱신되었습니다." + hoursNotice)));
				}
			} else {
				if (isOpen) {
					sm.applyNews(1.0); // the time was skipped past the last update
					sdm.updateAll();
					ssm.updateShop();
					ssm.updateSelectionInv();
					sc.saveStocks();
					isOpen = false;
					sm.setOpen(false);
					coinSales.settle();
					Bukkit.broadcast(sm.icon().append(ColorUtils.chat(" 주식 시장이 &c마감&f되었습니다. 다음 날 아침에 개장됩니다.")));
				}
			}
			coinSales.payOut();
		}, 0L, sc.getSchedulerInterval());
	}

	@Override
	public void stopTask() {
		if (this.task != null) {
			this.task.cancel();
			this.task = null;
		}
	}
}

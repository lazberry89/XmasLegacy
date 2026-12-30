package org.lazberry.xmaslegacy.role.shop.role;

import org.lazberry.xmaslegacy.balance.Balance;
import lombok.Data;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.role.shop.role.farmer.OraxenItemShop;
import org.lazberry.xmaslegacy.role.shop.role.farmer.guide.FarmerGuideBook;
import org.lazberry.xmaslegacy.role.shop.role.farmer.FarmerSelectionGui;
import org.lazberry.xmaslegacy.role.shop.role.fisherman.FishSellingShop;
import org.lazberry.xmaslegacy.role.shop.role.hunter.HunterSellingShop;
import org.lazberry.xmaslegacy.role.shop.role.miner.MinerBuyingShop;
import org.lazberry.xmaslegacy.role.shop.role.miner.MinerSellingShop;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.stream.Stream;

@Components.Exclude(type = ServerType.LOBBY)
public class RoleShopManager {
	private final Farmer farmer = new Farmer();
	private final Fisherman fisherman = new Fisherman();
	private final Miner miner = new Miner();
	private final Hunter hunter = new Hunter();
	private final XmasLegacy plugin;

	@Inject
	public RoleShopManager(XmasLegacy plugin) {
		this.plugin = plugin;
	}

	public Farmer farmer() {
		return farmer;
	}
	public Fisherman fisherman() {
		return fisherman;
	}
	public Miner miner() {
		return miner;
	}
	public Hunter hunter() {
		return hunter;
	}

	/**
	 * Farmer shops deal in CustomCrops items (Oraxen ids from plugins/Oraxen/items/customcrops) and, on pages of their
	 * own, in the vanilla crops the farmer's passives work on. Melons, pumpkins and sugar cane are left out: the
	 * passives do not touch them and machines harvest them unattended.
	 *
	 * Price model: other jobs earn about 200-300k$/hour, so a working farm of 48 pots
	 * (two 5x5 top sprinkler fields) should earn ~250k$/hour, i.e. ~5,200$ per pot per hour.
	 * Measured 2026-11-22 (corn, 22 sprinkler-watered pots, no fertilizer): most were ripe at 6 minutes,
	 * a few took 9, so a 3-stage crop is ~6.5 minutes (~2.2 per stage): 5 stages ~11, a regrowing vine ~9.
	 * Normal price = value per harvest / (average yield x 1.25), where 1.25 is the average
	 * quality multiplier at the default 85/10/5% normal/silver/gold odds with silver x2 and gold x4.
	 * Seeds drop back on harvest, so seed prices are a start-up cost only.
	 *
	 * Vanilla crops pay about 100$ per harvest with the passive's 1-3 extra drops, 35$ to 65$ without: ~150k$/hour at
	 * 1,500 harvests, below the special crops, which cost more to set up.
	 */
	@Data
	public class Farmer {
		private final List<OraxenItemShop.Entry> tools = List.of(
				new OraxenItemShop.Entry("farmer_guide_book", price("tools", "farmer_guide_book", 100), FarmerGuideBook::create),
				entry("tools", "dry_pot", 1_000), entry("tools", "greenhouse_glass", 500),
				entry("tools", "watering_can_1", 2_000), entry("tools", "watering_can_2", 8_000),
				entry("tools", "watering_can_3", 25_000), entry("tools", "watering_can_4", 60_000),
				entry("tools", "sprinkler_1_item", 10_000), entry("tools", "sprinkler_2_item", 30_000), entry("tools", "sprinkler_3_item", 80_000),
				entry("tools", "scarecrow", 15_000), entry("tools", "soil_surveyor", 5_000),
				entry("tools", "quality_1", 1_500), entry("tools", "quality_2", 3_500), entry("tools", "quality_3", 7_000),
				entry("tools", "yield_increase_1", 1_500), entry("tools", "yield_increase_2", 3_500), entry("tools", "yield_increase_3", 7_000),
				entry("tools", "speed_grow_1", 1_000), entry("tools", "speed_grow_2", 2_500), entry("tools", "speed_grow_3", 5_000),
				entry("tools", "soil_retain_1", 500), entry("tools", "soil_retain_2", 1_200), entry("tools", "soil_retain_3", 2_500),
				entry("tools", "variation_1", 1_000), entry("tools", "variation_2", 2_500), entry("tools", "variation_3", 5_000)
		);

		private final List<OraxenItemShop.Entry> seeds = List.of(
				entry("seeds", "cabbage_seeds", 100), entry("seeds", "chinese_cabbage_seeds", 100), entry("seeds", "corn_seeds", 100),
				entry("seeds", "eggplant_seeds", 100), entry("seeds", "garlic_seeds", 100), entry("seeds", "pineapple_seeds", 100),
				entry("seeds", "hop_seeds", 200),
				entry("seeds", "tomato_seeds", 150), entry("seeds", "pepper_seeds", 150),
				entry("seeds", "grape_seeds", 500), entry("seeds", "pitaya_seeds", 500),
				entry("seeds", "redpacket_seeds", 200)
		);

		private final List<OraxenItemShop.Entry> crops = Stream.of(
				// 3 stages, 1 per harvest
				qualities("crops", "cabbage", 450), qualities("crops", "chinese_cabbage", 450),
				qualities("crops", "corn", 450), qualities("crops", "pineapple", 450),
				// 3 stages, several per harvest
				qualities("crops", "eggplant", 130), qualities("crops", "hop", 130),
				qualities("crops", "garlic", 100), // 4 per harvest, any season and never withers
				// 5 stages
				qualities("crops", "tomato", 300), qualities("crops", "pepper", 165),
				// vines that regrow from stage 4
				qualities("crops", "grape", 150), qualities("crops", "pitaya", 140), // pitaya needs no water
				List.of(
						entry("crops", "golden_tomato", 4_000), // rare variation, needs a golden hoe
						entry("crops", "redpacket", 455)        // no quality, no seed drop: covers a 200$ seed each harvest
				)
		).flatMap(List::stream).toList();

		static final List<OraxenItemShop.Entry> VANILLA_CROPS = List.of(
				vanilla("vanilla-crops", Material.WHEAT, 35), vanilla("vanilla-crops", Material.BEETROOT, 35),
				vanilla("vanilla-crops", Material.CARROT, 18), vanilla("vanilla-crops", Material.POTATO, 18),
				vanilla("vanilla-crops", Material.NETHER_WART, 20), vanilla("vanilla-crops", Material.COCOA_BEANS, 20),
				vanilla("vanilla-crops", Material.SWEET_BERRIES, 10)
		);

		/** Villagers turn as few as 4 carrots, potatoes or nether warts into an emerald, which the miner shop buys at 8,000$ (+30%). */
		static final int TRADED_SEED_PRICE = 3_000;

		static final List<OraxenItemShop.Entry> VANILLA_SEEDS = List.of(
				vanilla("vanilla-seeds", Material.WHEAT_SEEDS, 50), vanilla("vanilla-seeds", Material.BEETROOT_SEEDS, 50), vanilla("vanilla-seeds", Material.COCOA_BEANS, 100),
				vanilla("vanilla-seeds", Material.CARROT, TRADED_SEED_PRICE), vanilla("vanilla-seeds", Material.POTATO, TRADED_SEED_PRICE),
				vanilla("vanilla-seeds", Material.NETHER_WART, TRADED_SEED_PRICE)
		);

		private final FarmerSelectionGui selectionGui = new FarmerSelectionGui(plugin);
		private final OraxenItemShop toolShop = new OraxenItemShop("농부 도구상점", OraxenItemShop.Mode.BUY, tools);
		private final OraxenItemShop seedShop = new OraxenItemShop("씨앗상점", OraxenItemShop.Mode.BUY, seeds);
		private final OraxenItemShop cropShop = new OraxenItemShop("작물판매", OraxenItemShop.Mode.SELL, crops);
		private final OraxenItemShop vanillaSeedShop = new OraxenItemShop("바닐라 씨앗상점", OraxenItemShop.Mode.BUY, VANILLA_SEEDS);
		private final OraxenItemShop vanillaCropShop = new OraxenItemShop("바닐라 작물판매", OraxenItemShop.Mode.SELL, VANILLA_CROPS);

		private static OraxenItemShop.Entry entry(String list, String id, int price) {
			return new OraxenItemShop.Entry(id, price(list, id, price));
		}

		private static OraxenItemShop.Entry vanilla(String list, Material material, int price) {
			return new OraxenItemShop.Entry(material.name(), price(list, material.name(), price), () -> new ItemStack(material));
		}

		private static Balance.Num price(String list, String id, int price) {
			return Balance.of("role-shop.farmer." + list + "." + id, price);
		}

		/** Normal, silver star and golden star quality of one crop, the stars a multiple of the normal one. */
		private static List<OraxenItemShop.Entry> qualities(String list, String crop, int base) {
			var normal = price(list, crop, base);
			return List.of(new OraxenItemShop.Entry(crop, normal),
					new OraxenItemShop.Entry(crop + "_silver_star", () -> (int) (normal.getAsInt() * Balance.SILVER_STAR.getAsDouble())),
					new OraxenItemShop.Entry(crop + "_golden_star", () -> (int) (normal.getAsInt() * Balance.GOLDEN_STAR.getAsDouble())));
		}
	}

	@Data
	public class Fisherman {
		private final FishSellingShop fishSellingShop = new FishSellingShop();
	}

	@Data
	public class Miner {
		private final MinerSellingShop minerSellingShop = new MinerSellingShop();
		private final MinerBuyingShop minerBuyingShop = new MinerBuyingShop(minerSellingShop);
	}

	@Data
	public class Hunter {
		private final HunterSellingShop sellingShop = new HunterSellingShop();
	}
}

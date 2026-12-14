package org.lazberry.xmaslegacy.shop.showcase;

import org.jetbrains.annotations.Nullable;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.Initiator;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.shop.goods.Goods;
import org.lazberry.xmaslegacy.shop.goods.GoodsConfig;
import org.lazberry.xmaslegacy.user.UserManager;
import org.lazberry.xmaslegacy.utils.ColorUtils;
import org.lazberry.xmaslegacy.utils.InfoUtils;
import org.lazberry.xmaslegacy.utils.InventoryHelper;
import org.lazberry.xmaslegacy.utils.KeyUtils;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

@Components.Exclude(type = ServerType.LOBBY)
public class ShowCaseManager implements Initiator {
	private final Map<String, ShowCase> showCase = new ConcurrentHashMap<>();
	private final Map<String, Goods> goods = new ConcurrentHashMap<>();
	/** Set name to the names of its goods; a set shares its names with the goods, so a showcase can show either. */
	private final Map<String, List<String>> sets = new ConcurrentHashMap<>();
	private final UserManager userManager;
	private final GoodsConfig goodsConfig;
	private final ShowCaseConfig caseConfig;
	private TextDisplay textDisplay;

	@Inject
	public ShowCaseManager(UserManager userManager, GoodsConfig goodsConfig, ShowCaseConfig caseConfig) {
		this.userManager = userManager;
		this.goodsConfig = goodsConfig;
		this.caseConfig = caseConfig;
	}

	@Override
	public void init() {
		cleanUp();
		goods.putAll(goodsConfig.loadSync());
		sets.putAll(goodsConfig.loadSets());
		showCase.putAll(caseConfig.loadSync(this::choicesOf));
	}

	private void cleanUp() {
		showCase.forEach((key, showCase) -> showCase.cleanUp());
		showCase.clear();
		goods.clear();
		sets.clear();
	}

	public Collection<ShowCase> getShowCases() {
		return Collections.unmodifiableCollection(showCase.values());
	}

	public Set<String> getGoodsNames() {
		return Collections.unmodifiableSet(goods.keySet());
	}

	public Collection<String> getSetNames() {
		return Collections.unmodifiableCollection(sets.keySet());
	}

	/** Whether goods or a set already has this name. */
	public boolean isNameTaken(String name) {
		return goods.containsKey(name) || sets.containsKey(name);
	}

	/** The goods with this name, or those of the set with this name; empty when there is none. */
	private List<Goods> choicesOf(String id) {
		Goods single = goods.get(id);
		if (single != null) return List.of(single);
		return sets.getOrDefault(id, List.of()).stream().map(goods::get).filter(Objects::nonNull).toList();
	}

	/** Creates the set, or adds to it when it exists, and refreshes its showcase; false when it would not fit the window. */
	public boolean addToSet(String name, List<String> goodsNames) {
		List<String> all = merged(sets.getOrDefault(name, List.of()), goodsNames);
		if (all.size() > ShowCaseSetInterface.MAX_GOODS) return false;
		sets.put(name, all);
		refreshShowCase(name);
		save();
		return true;
	}

	/** Both in order, each name once. */
	static List<String> merged(List<String> current, List<String> added) {
		return Stream.concat(current.stream(), added.stream()).distinct().toList();
	}

	public int getSetSize(String name) {
		return sets.getOrDefault(name, List.of()).size();
	}

	/** Removes the set and its showcase; its goods stay. */
	public boolean removeSet(String name) {
		if (sets.remove(name) == null) return false;
		refreshShowCase(name);
		save();
		return true;
	}

	/** Puts the showcase up again with what its id offers now; takes it down when that is nothing. */
	private void refreshShowCase(String id) {
		ShowCase old = showCase.remove(id);
		if (old == null) return;
		old.cleanUp();
		List<Goods> choices = choicesOf(id);
		if (!choices.isEmpty()) putShowCase(id, choices, old.getBaseLocation(), old.getFace());
	}

	private void putShowCase(String id, List<Goods> choices, Location location, BlockFace face) {
		ShowCase s = new ShowCase(id, choices);
		s.spawnShowcase(location);
		s.spawnWallButton(location, face);
		showCase.put(id, s);
	}

	public void registerGoods(String name, ItemStack item, int initial) {
		goods.putIfAbsent(name, new Goods(name, item.clone(), initial));
		save();
	}

	public void registerGoods(String name, ItemStack item, int initial, boolean changeName) {
		goods.putIfAbsent(name, new Goods(name, item.clone(), initial, changeName));
		save();
	}

	public boolean removeGoods(String name) {
		if (goods.containsKey(name)) {
			goods.remove(name);
			refreshShowCase(name);
			for (String set : List.copyOf(sets.keySet())) {
				List<String> left = sets.get(set).stream().filter(g -> !g.equals(name)).toList();
				if (left.size() == sets.get(set).size()) continue;
				if (left.isEmpty()) sets.remove(set);
				else sets.put(set, left);
				refreshShowCase(set);
			}
			save();
			return true;
		}
		return false;
	}

	public boolean removeShowCase(String name) {
		var s = showCase.remove(name);
		if (s != null) {
		    s.cleanUp();
		    save();
		    return true;
		}
		return false;
	}

	public boolean spawnShowCase(String id, Location location, BlockFace face) {
		if (showCase.containsKey(id)) return false;

		List<Goods> choices = choicesOf(id);
		if (choices.isEmpty()) return false;

		putShowCase(id, choices, location, face);
		save();
		return true;
	}

	public @Nullable ShowCase findShowCase(String id) {
		return showCase.get(id);
	}

	/** The goods with this name while some showcase sells them, alone or in a set; null otherwise. */
	public @Nullable Goods findGoods(String name) {
		Goods g = goods.get(name);
		return g != null && showCase.values().stream().anyMatch(s -> s.getChoices().contains(g)) ? g : null;
	}

	public boolean purchase(Player player, String clicked) {
		return purchase(player, clicked, 1);
	}

	/** Takes price x amount at once; false (nothing taken) when it is not affordable or the goods are gone. */
	public boolean purchase(Player player, String clicked, int amount) {
		Goods g = findGoods(clicked);
		if (g == null || !g.canSell(amount)) return false;
		long total = (long) g.getPrice() * amount;
		if (total > Integer.MAX_VALUE) return false; // withdraw takes an int

		if (userManager.withdraw(player.getUniqueId(), (int) total)) {
			ItemStack[] items = new ItemStack[amount];
			java.util.Arrays.fill(items, g.getItem()); // giveItemOrKeep clones each
			InventoryHelper.giveItemOrKeep(player, items);
			if (!g.isUnlimited()) {
				g.consume(amount);
				save();
			}
			return true;
		}
		return false;
	}

	/** Admin edit from the showcase window; false when the goods are gone. */
	public boolean editGoods(String name, String displayName, int price, int stock) {
		Goods g = findGoods(name);
		if (g == null) return false;
		g.setDisplayName(displayName);
		g.setBasePrice(price);
		g.setStock(stock);
		save();
		return true;
	}

	public void sendInfo(Player player, String id) {
		Goods g = goods.get(id);
		if (g == null) {
			InfoUtils.error(player, "존재하지 않는 상품입니다.");
			return;
		}
		String msg = String.format("""
          
          
          
          
          
          
          
          &7&m----------------------------------
          &f&l[ &e&lSHOP &f&l] &7상품 정보
          
          &f▪ 상품명: &b%s
          &f▪ 가격: &a%,d원
          &7&m----------------------------------""", g.getDisplayName(), g.getPrice());
		player.sendMessage(ColorUtils.chat(msg));
		player.playSound(player, Sound.ITEM_BOOK_PAGE_TURN, 1.0f, 1.0f);
	}

	public void removeInfoDisplay(Entity entity) {
		if (entity == null || !entity.isValid()) {
			if (this.textDisplay != null) {
				this.textDisplay.remove();
				this.textDisplay = null;
			}
		} else if (KeyUtils.hasKey(entity, KeyUtils.get("info_display"))) {
			entity.remove();
			this.textDisplay = null;
		}
	}

	public TextDisplay spawnInfoTextDisplay(Player player, Location targetLoc) {
		Location spawnLoc = targetLoc.clone();
		spawnLoc.setYaw(player.getLocation().getYaw() + 180f);
		spawnLoc.setPitch(0f);

		String text = """
        &c&l🎄 &e&lCHRISTMAS HIDDEN SHOP &c&l🎄
        &f&l[ 크리스마스 히든 치장품 상점 ]
        
        &f▪ &b&l우클릭 &7: &f상품 정보 & 구매
        &8(모바일: 우클릭 정보, Shift + 우클릭 구매)
        
        &7&o※ 성탄절 한정 상품이 판매 중입니다.
        """;

		return spawnLoc.getWorld().spawn(spawnLoc, TextDisplay.class, display -> {
			display.text(ColorUtils.chat(text));
			display.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
			display.setBillboard(TextDisplay.Billboard.FIXED);
			display.setShadowed(true);
			display.setBrightness(new Display.Brightness(15, 15));
			display.setSeeThrough(false);

			KeyUtils.set(display, KeyUtils.get("info_display"), true);
			display.setLineWidth(200);
			display.setPersistent(true);
			this.textDisplay = display;
		});
	}

	/** On every change: saving only at shutdown lost them in a crash. */
	private void save() {
		caseConfig.saveSync(showCase);
		goodsConfig.saveSync(goods, sets);
	}

	private void finalizeCleanUp() {
		var worlds = Bukkit.getWorlds();
		if (worlds.isEmpty()) return;

		worlds.forEach(world ->
			world.getEntities().stream()
					.filter(e -> KeyUtils.hasKey(e, ShowCase.key))
					.forEach(Entity::remove));
	}

	@Override
	public void close() {
		save();
		cleanUp();
		finalizeCleanUp();
	}
}

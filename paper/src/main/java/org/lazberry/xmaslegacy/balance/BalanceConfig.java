package org.lazberry.xmaslegacy.balance;

import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.lazberry.xmaslegacy.Constants;
import org.lazberry.xmaslegacy.XmasLegacy;
import org.lazberry.xmaslegacy.casino.shop.CasinoShop;
import org.lazberry.xmaslegacy.enchant.material.shop.EnchantMaterialShop;
import org.lazberry.xmaslegacy.enchant.material.shop.ProtectorShop;
import org.lazberry.xmaslegacy.enchant.transcend.TranscendInterface;
import org.lazberry.xmaslegacy.enchant.transcend.TranscendRules;
import org.lazberry.xmaslegacy.framework.Initiator;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;
import org.lazberry.xmaslegacy.framework.annotation.Inject;
import org.lazberry.xmaslegacy.quest.DailyQuest;
import org.lazberry.xmaslegacy.quest.StarterQuest;
import org.lazberry.xmaslegacy.region.screen.WarmthSubscribeInterface;
import org.lazberry.xmaslegacy.role.passive.listeners.HunterPassiveListener;
import org.lazberry.xmaslegacy.role.shop.role.RoleShop;
import org.lazberry.xmaslegacy.role.shop.role.RoleShopManager;
import org.lazberry.xmaslegacy.role.shop.role.farmer.OraxenItemShop;
import org.lazberry.xmaslegacy.role.shop.role.miner.MinerBuyingShop;
import org.lazberry.xmaslegacy.temperature.WarmthLevel;

import java.io.File;
import java.io.IOException;
import java.util.List;

/** balance.yml. The plugin only adds what is missing to it, so edits made while the server runs are never overwritten. */
@Slf4j
@Components.Exclude(type = ServerType.LOBBY)
public class BalanceConfig implements Initiator {
	private static final List<String> HEADER = List.of(
			"가격, 보상, 확률 모음. 고친 뒤 이 서버에서 /밸런스 리로드 를 치면 바로 적용됩니다.",
			"메인과 야생은 파일이 따로 있으니 둘 다 고치고 각각 리로드하세요. 값은 0 이상의 숫자만 됩니다.",
			"",
			"role-shop: 직업 상점 (farmer 농부, fisherman 어부, miner 광부, hunter 사냥꾼, own-job-bonus 직업 보너스)",
			"role-shop.miner-buy: 유저가 광물을 사는 가격 (되팔아 이득이 날 만큼 낮으면 자동으로 올려 받음)",
			"role-passive.farmer.special-crop: 농부가 특수작물(CustomCrops)을 수확할 때 추가로 나오는 개수와 직업 경험치 / role-passive.farmer.exp-multiplier: 농부가 수확할 때 얻는 직업 경험치 배율",
			"role-passive.fisherman: 어부의 입질 대기 시간 배율(bite-wait, 작을수록 빠름), 생선을 2마리 낚을 확률(double-catch-chance), 직업 경험치 배율(exp-multiplier)",
			"hunter-bounty: 사냥꾼 현상금(cooldown-seconds는 보상을 받은 뒤 다음 보상까지의 초) / enchant-shop: 강화재료 상점 / enchant.click-repair: 클릭 수리 비율(netherite-by-diamond는 네더라이트를 다이아로 수리할 때) / enchant.auto-smelt-level: 자동 제련이 되는 곡괭이 강화 단계",
			"transcendence: 장비 초월 (stones 단계별 초월석 개수, weight 등급 비율, 나머지는 장비별 능력치. 이미 초월한 장비에도 적용됨)",
			"casino: 카지노 / port-mine: 항구 광산 속도 제한 (20틱 = 1초, 클수록 느림) / frozen: 심장 조각 확률, 프로즌을 잡은 사람마다 받는 프로즌의 마력 개수(power-drops)와 초월석 개수(transcendence-stone-drops)",
			"world-reaper: 야생 월드리퍼 대기(초) / warmth-subscription: 온기 구독 / catalog: 도감 보상",
			"blueprint: 도면 기본가 / money: 송금 세금과 첫 접속 지급금 / quest: 퀘스트 보상",
			"",
			"광석 확률은 mine_config.yml, 직업 능력은 roles.yml, 시체상자는 death_box.yml, 주식은 stock_settings.yml 에 있고",
			"같은 명령으로 함께 다시 읽습니다.");

	private final File file;

	/** The shops are asked for because their prices belong in the file from the start. */
	@Inject
	public BalanceConfig(XmasLegacy plugin, RoleShopManager shops) {
		this.file = new File(plugin.getDataFolder(), "balance.yml");
	}

	@Override
	public void init() {
		// These name their numbers when they are first used.
		DailyQuest.values();
		StarterQuest.values();
		WarmthLevel.values();
		HunterPassiveListener.Bounty.values();
		EnchantMaterialShop.discounts();
		TranscendRules.loadNumbers();
		try {
			load();
		} catch (IOException | InvalidConfigurationException e) {
			log.error("balance.yml could not be read, the defaults are used.", e);
		}
	}

	/** On the main thread. A file that cannot be read changes nothing. Returns the paths with an unusable value. */
	List<String> load() throws IOException, InvalidConfigurationException {
		var yaml = new YamlConfiguration();
		if (file.exists()) yaml.load(file);
		else yaml.options().setHeader(HEADER);
		String before = yaml.saveToString();
		List<String> bad = Balance.load(yaml);
		if (!bad.isEmpty()) log.warn("balance.yml: not a number of 0 or more, the default is used: {}", bad);
		if (!before.equals(yaml.saveToString())) yaml.save(file);

		Constants.transferTaxPercent = Math.min(100, Balance.TRANSFER_TAX.getAsInt());
		// An open page shows the old price but would charge the new one.
		for (var p : Bukkit.getOnlinePlayers()) {
			var holder = p.getOpenInventory().getTopInventory().getHolder(false);
			if (holder instanceof RoleShop || holder instanceof MinerBuyingShop || holder instanceof OraxenItemShop || holder instanceof CasinoShop || holder instanceof ProtectorShop
					|| holder instanceof EnchantMaterialShop || holder instanceof TranscendInterface || holder instanceof WarmthSubscribeInterface) p.closeInventory();
		}
		return bad;
	}
}

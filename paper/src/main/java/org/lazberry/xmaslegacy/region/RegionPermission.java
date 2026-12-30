package org.lazberry.xmaslegacy.region;

import lombok.Getter;
import org.bukkit.Material;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;

/** What visitors or friends (not the owner) may do inside a region. */
@Getter
public enum RegionPermission {
	ENTRY("입장", Material.IRON_BOOTS, "구역 안으로 들어올 수 있습니다."),
	BREAK("블록 파괴", Material.IRON_PICKAXE, "블록을 부수거나 경작지를 밟을 수 있습니다."),
	PLACE("블록 설치", Material.GRASS_BLOCK, "블록을 놓거나 뼛가루·괭이 등 아이템을 블록에 쓸 수 있습니다."),
	CONTAINER("보관함 열기", Material.CHEST, "상자, 화로, 통 같은 보관함을 열 수 있습니다."),
	USE("문·버튼 사용", Material.OAK_DOOR, "문, 버튼, 레버, 발판 등 작동 블록을 쓸 수 있습니다."),
	BUCKET("양동이 사용", Material.WATER_BUCKET, "물이나 용암을 붓거나 뜰 수 있습니다."),
	ENTITY_INTERACT("엔티티 상호작용", Material.ARMOR_STAND, "주민, 동물, 액자, 갑옷 거치대를 우클릭할 수 있습니다."),
	ENTITY_DAMAGE("동물·몹 공격", Material.IRON_SWORD, "동물, 몹, 액자, 그림을 공격하거나 부술 수 있습니다."),
	PVP("플레이어 공격", Material.DIAMOND_SWORD, "구역 안의 다른 플레이어를 공격할 수 있습니다."),
	ITEM_PICKUP("아이템 줍기", Material.HOPPER, "바닥에 떨어진 아이템을 주울 수 있습니다.");

	private final String displayName;
	private final Material icon;
	private final String description;

	RegionPermission(String displayName, Material icon, String description) {
		this.displayName = displayName;
		this.icon = icon;
		this.description = description;
	}

	/** What a new region allows: the old default was entry only. */
	public static Set<RegionPermission> defaults() {
		return EnumSet.of(ENTRY);
	}

	/** What a new friend may do until the owner changes it: walk around and use things, but not build, open chests or attack. */
	public static Set<RegionPermission> friendDefaults() {
		return EnumSet.of(ENTRY, USE, ENTITY_INTERACT, ITEM_PICKUP);
	}

	/** Matches the Korean name (spaces and · ignored) or the enum name, for the command. */
	public static @Nullable RegionPermission parse(String input) {
		String key = input.replace(" ", "").replace("·", "");
		return Arrays.stream(values())
				.filter(p -> p.name().equalsIgnoreCase(key)
						|| p.displayName.replace(" ", "").replace("·", "").equals(key))
				.findFirst().orElse(null);
	}
}

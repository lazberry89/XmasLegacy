package org.lazberry.xmaslegacy.enchant.listener.xmaslegacy;

import org.bukkit.Bukkit;
import org.bukkit.Keyed;
import org.bukkit.NamespacedKey;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRecipeDiscoverEvent;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.enchant.material.MaterialRecipeManager;
import org.lazberry.xmaslegacy.framework.ServerType;
import org.lazberry.xmaslegacy.framework.annotation.Components;

import java.util.ArrayList;
import java.util.List;

/** 이 플러그인이 등록한 조합법을 모두 바닐라 조합법 책에 띄운다. 새 조합법도 등록만 하면 저절로 뜬다. */
@Listeners
@Components.Exclude(type = ServerType.LOBBY)
public class RecipeBookListener implements Listener {
	@EventHandler
	public void join(PlayerJoinEvent e) {
		e.getPlayer().undiscoverRecipes(MaterialRecipeManager.BY_TAG);
		e.getPlayer().discoverRecipes(own());
	}

	/** 태그 레시피로 조합하면 바닐라가 그 레시피도 책에 넣어, 재료가 종이로 보이는 조합법이 하나 더 뜬다. */
	@EventHandler
	public void discover(PlayerRecipeDiscoverEvent e) {
		if (MaterialRecipeManager.BY_TAG.contains(e.getRecipe())) e.setCancelled(true);
	}

	static List<NamespacedKey> own() {
		String ours = MaterialRecipeManager.KEY_TOTEM.getNamespace();
		List<NamespacedKey> keys = new ArrayList<>();
		Bukkit.recipeIterator().forEachRemaining(r -> {
			if (r instanceof Keyed k && k.getKey().getNamespace().equals(ours) && !MaterialRecipeManager.BY_TAG.contains(k.getKey())) keys.add(k.getKey());
		});
		return keys;
	}
}

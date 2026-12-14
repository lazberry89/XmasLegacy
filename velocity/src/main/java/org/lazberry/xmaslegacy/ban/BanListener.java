package org.lazberry.xmaslegacy.ban;

import com.velocitypowered.api.event.EventTask;
import com.velocitypowered.api.event.ResultedEvent;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.LoginEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.lazberry.xmaslegacy.LazberryRegistryFramework.annotation.Listeners;
import org.lazberry.xmaslegacy.Velocity;
import org.lazberry.xmaslegacy.user.NetworkBans;

/** Turns banned players away at the proxy, so a ban covers every server behind it. */
@Listeners
public class BanListener {

	@Subscribe
	public EventTask refuseBanned(LoginEvent e) {
		return EventTask.async(() -> {
			try {
				if (!NetworkBans.isBanned(e.getPlayer().getUniqueId())) return;
				e.setResult(ResultedEvent.ComponentResult.denied(Component.text("서버에서 차단되었습니다.", NamedTextColor.RED)));
			} catch (Exception ex) {
				// Let them in: otherwise nobody could join while Redis is down.
				Velocity.logger().warn("Could not check the ban of {}: {}", e.getPlayer().getUsername(), ex.getMessage());
			}
		});
	}
}

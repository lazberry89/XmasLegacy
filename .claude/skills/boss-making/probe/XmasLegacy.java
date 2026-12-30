package org.lazberry.xmaslegacy;

import com.mojang.authlib.GameProfile;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import org.bukkit.*;
import org.bukkit.craftbukkit.CraftServer;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.UUID;

/** Stands in for the real plugin on the throwaway server. */
public class XmasLegacy extends JavaPlugin {
	private static XmasLegacy instance;
	public static XmasLegacy getInstance() { return instance; }

	@Override public void onEnable() {
		instance = this;
		Bukkit.getScheduler().runTaskLater(this, () -> {
			try { org.lazberry.xmaslegacy.wild.frozen.Probe.start(this); }
			catch (Throwable t) { t.printStackTrace(); Bukkit.shutdown(); }
		}, 100);
	}

	/** A player without a client. */
	public static ServerPlayer join(String name, Location at) {
		var server = ((CraftServer) Bukkit.getServer()).getServer();
		var profile = new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), name);
		var p = new ServerPlayer(server, ((CraftWorld) at.getWorld()).getHandle(), profile, ClientInformation.createDefault());
		var c = new Connection(PacketFlow.SERVERBOUND);
		var ch = new EmbeddedChannel(c) { // BetterModel writes from its own threads, and this channel is made for one: without the locks a run hangs now and then
			@Override public synchronized ChannelFuture write(Object m) { return super.write(m); }
			@Override public synchronized ChannelFuture write(Object m, ChannelPromise p) { return super.write(m, p); }
			@Override public synchronized ChannelFuture writeAndFlush(Object m) { return super.writeAndFlush(m); }
			@Override public synchronized ChannelFuture writeAndFlush(Object m, ChannelPromise p) { return super.writeAndFlush(m, p); }
			@Override public synchronized io.netty.channel.Channel flush() { return super.flush(); }
			@Override public synchronized <T> T readOutbound() { return super.readOutbound(); }
		};
		c.channel = ch;
		c.address = new java.net.InetSocketAddress("127.0.0.1", 1);
		server.getPlayerList().placeNewPlayer(c, p, CommonListenerCookie.createInitial(profile, false));
		p.getBukkitEntity().teleport(at);
		Bukkit.getScheduler().runTaskTimer(instance, () -> { p.doTick(); Object o; while ((o = ch.readOutbound()) != null) if (o instanceof net.minecraft.network.protocol.game.ClientboundSystemChatPacket m) System.out.println("PROBE CHAT " + name + ": " + m.content().getString()); }, 1, 1);
		return p;
	}
}

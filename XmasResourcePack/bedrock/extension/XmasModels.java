import org.cloudburstmc.math.vector.Vector2f;
import org.cloudburstmc.math.vector.Vector3f;
import org.cloudburstmc.protocol.bedrock.data.entity.EntityDataMap;
import org.cloudburstmc.protocol.bedrock.data.entity.EntityDataTypes;
import org.cloudburstmc.protocol.bedrock.packet.AddEntityPacket;
import org.cloudburstmc.protocol.bedrock.packet.MoveEntityAbsolutePacket;
import org.cloudburstmc.protocol.bedrock.packet.RemoveEntityPacket;
import org.cloudburstmc.protocol.bedrock.packet.SetEntityDataPacket;
import org.geysermc.event.subscribe.Subscribe;
import org.geysermc.geyser.api.entity.custom.CustomEntityDefinition;
import org.geysermc.geyser.api.event.bedrock.SessionLoginEvent;
import org.geysermc.geyser.api.event.lifecycle.GeyserDefineEntitiesEvent;
import org.geysermc.geyser.api.extension.Extension;
import org.geysermc.geyser.session.GeyserSession;
import org.geysermc.mcprotocollib.network.Session;
import org.geysermc.mcprotocollib.network.event.session.SessionAdapter;
import org.geysermc.mcprotocollib.network.packet.Packet;
import org.geysermc.mcprotocollib.protocol.packet.common.clientbound.ClientboundCustomPayloadPacket;
import org.geysermc.mcprotocollib.protocol.packet.common.serverbound.ServerboundCustomPayloadPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.ClientboundLoginPacket;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.kyori.adventure.key.Key;

/** Shows phones the BetterModel mobs. The server (PhoneModel) says over a plugin channel what stands where and what it plays; the shapes are in the Bedrock pack (mobs.py). */
public class XmasModels implements Extension {
	private static final String CHANNEL = "xmas:model";
	private static final List<String> MODELS = List.of("frozen_boss", "frozen_boss_ice", "frozen_warrior", "frozen_wraith", "frozen_circle", "frozen_icicle", "frozen_beam", "frozen_wall",
			"frost_crystal", "frost_dragon", "frost_dragon_dust");

	@Subscribe
	public void define(GeyserDefineEntitiesEvent event) {
		for (String model : MODELS) event.register(CustomEntityDefinition.of("xmas:" + model));
	}

	@Subscribe
	public void login(SessionLoginEvent event) {
		GeyserSession session = (GeyserSession) event.connection();
		// The connection to Java is made right after this event.
		session.scheduleInEventLoop(() -> listen(session, 0), 50, java.util.concurrent.TimeUnit.MILLISECONDS);
	}

	private void listen(GeyserSession session, int tries) {
		if (session.isClosed() || tries > 1200) return;
		if (session.getDownstream() == null) {
			session.scheduleInEventLoop(() -> listen(session, tries + 1), 50, java.util.concurrent.TimeUnit.MILLISECONDS);
			return;
		}
		session.getDownstream().getSession().addListener(new Stage(session));
	}

	/** What one phone sees. */
	private final class Stage extends SessionAdapter {
		private final GeyserSession session;
		private final Map<Integer, Long> shown = new HashMap<>();

		Stage(GeyserSession session) {
			this.session = session;
		}

		@Override
		public void packetReceived(Session from, Packet packet) {
			if (packet instanceof ClientboundLoginPacket) session.executeInEventLoop(() -> { // another server, which first has to hear that this one can see models
				shown.values().forEach(this::remove);
				shown.clear();
				session.sendDownstreamPacket(new ServerboundCustomPayloadPacket(Key.key("minecraft:register"), CHANNEL.getBytes(StandardCharsets.US_ASCII)));
			});
			else if (packet instanceof ClientboundCustomPayloadPacket p && p.getChannel().asString().equals(CHANNEL)) session.executeInEventLoop(() -> {
				try {
					read(new DataInputStream(new ByteArrayInputStream(p.getData())));
				} catch (IOException | RuntimeException e) {
					logger().error("Broken model message", e);
				}
			});
		}

		private void read(DataInputStream in) throws IOException {
			int what = in.readByte(), id = in.readInt();
			Long known = shown.get(id);
			switch (what) {
				case 0 -> {
					if (known != null) remove(known);
					String model = in.readUTF();
					if (!MODELS.contains(model)) return;
					long at = session.getEntityCache().nextEntityId();
					shown.put(id, at);
					var add = new AddEntityPacket();
					add.setIdentifier("xmas:" + model);
					add.setRuntimeEntityId(at);
					add.setUniqueEntityId(at);
					add.setMotion(Vector3f.ZERO);
					EntityDataMap data = add.getMetadata();
					data.put(EntityDataTypes.SCALE, in.readFloat());
					data.put(EntityDataTypes.VARIANT, in.readInt());
					data.put(EntityDataTypes.WIDTH, 0.01f); // what is hit is the mob in it
					data.put(EntityDataTypes.HEIGHT, 0.01f);
					add.setPosition(Vector3f.from(in.readFloat(), in.readFloat(), in.readFloat()));
					float yaw = in.readFloat();
					add.setRotation(Vector2f.from(in.readFloat(), yaw));
					add.setHeadRotation(yaw);
					add.setBodyRotation(yaw);
					session.sendUpstreamPacket(add);
				}
				case 1 -> {
					if (known == null) return;
					var move = new MoveEntityAbsolutePacket();
					move.setRuntimeEntityId(known);
					move.setPosition(Vector3f.from(in.readFloat(), in.readFloat(), in.readFloat()));
					float yaw = in.readFloat();
					move.setRotation(Vector3f.from(in.readFloat(), yaw, yaw));
					session.sendUpstreamPacket(move);
				}
				case 2 -> {
					if (known == null) return;
					var set = new SetEntityDataPacket();
					set.setRuntimeEntityId(known);
					set.getMetadata().put(EntityDataTypes.VARIANT, in.readInt());
					session.sendUpstreamPacket(set);
				}
				case 3 -> {
					if (known != null) remove(known);
					shown.remove(id);
				}
			}
		}

		private void remove(long at) {
			var remove = new RemoveEntityPacket();
			remove.setUniqueEntityId(at);
			session.sendUpstreamPacket(remove);
		}
	}
}

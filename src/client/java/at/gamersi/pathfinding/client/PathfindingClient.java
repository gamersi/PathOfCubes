package at.gamersi.pathfinding.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import at.gamersi.pathfinding.network.RunPathPayload;

public class PathfindingClient implements ClientModInitializer {

	@Override
	public void onInitializeClient() {
		PayloadTypeRegistry.playS2C().register(RunPathPayload.ID, RunPathPayload.CODEC);
		PathClientRunner.init();
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			if (client.player != null) {
				client.player.getAbilities().flying = false;
			}
		});
	}
}

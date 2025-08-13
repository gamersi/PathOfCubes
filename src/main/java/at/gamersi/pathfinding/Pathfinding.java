package at.gamersi.pathfinding;

import at.gamersi.pathfinding.command.PathfindCommand;
import at.gamersi.pathfinding.network.RunPathPayload;
import at.gamersi.pathfinding.runtime.PlayerPathRunner;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

public class Pathfinding implements ModInitializer {

	@Override
	public void onInitialize() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> PathfindCommand.register(dispatcher, registryAccess));
		ServerTickEvents.END_SERVER_TICK.register(server -> PlayerPathRunner.INSTANCE.tick(server));
	}
}

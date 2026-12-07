package toni.chunkactivitytracker.platform.fabric;

//? fabric {
import toni.chunkactivitytracker.ChunkActivityTrackerClient;
import net.fabricmc.api.ClientModInitializer;

public final class FabricClientEntry implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ChunkActivityTrackerClient.init();
    }
}
//?}

package toni.chunkactivitytracker.foundation.config;

import toni.chunkactivitytracker.ChunkActivityTracker;
import toni.lib.config.ConfigBase;
import toni.lib.config.ConfigType;

/** config/chunkactivitytracker-server.toml, read and written by TxniLib's ConfigBase. */
public class AllConfigs {
    private static CServer server;

    public static CServer server() {
        return server;
    }

    public static void register() {
        if (server == null) server = ConfigBase.register(ChunkActivityTracker.MOD_ID, ConfigType.SERVER, CServer::new);
    }
}

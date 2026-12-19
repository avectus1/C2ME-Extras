package dev.avectus.c2meextras;

import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(C2MEExtras.MOD_ID)
public final class C2MEExtras {
    public static final String MOD_ID = "c2me_extras";
    public static final Logger LOGGER = LoggerFactory.getLogger("C2ME Extras");

    public C2MEExtras() {
        // The Sodium page is registered by Sodium itself through the "sodium:config_api_user" mod property.
        warnAboutDistantHorizons();
    }

    /**
     * C2ME-neoforge#17: C2ME and Distant Horizons both try to use every core, which
     * causes FPS drops while chunks generate. C2ME decides its thread count before
     * any addon can change it, so we can only point users to the setting.
     */
    private static void warnAboutDistantHorizons() {
        try {
            if (!ModList.get().isLoaded("distanthorizons")) return;
            if (C2MEConfigFile.isExplicit("globalExecutorParallelism")) return;
            long current = C2MEConfigFile.getLong("globalExecutorParallelism",
                    "com.ishland.c2me.base.common.GlobalExecutors", "GLOBAL_EXECUTOR_PARALLELISM",
                    Runtime.getRuntime().availableProcessors() / 2);
            LOGGER.warn("Distant Horizons is installed and C2ME uses its default of {} worker threads. "
                    + "If you get FPS drops while chunks generate, lower 'Worker Threads' in Video Settings > C2ME "
                    + "(or globalExecutorParallelism in c2me.toml) to about {} and restart.", current, Math.max(1, (current + 1) / 2));
        } catch (Throwable ignored) {
        }
    }
}

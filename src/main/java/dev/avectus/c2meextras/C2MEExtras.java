package dev.avectus.c2meextras;

import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(C2MEExtras.MOD_ID)
public final class C2MEExtras {
    public static final String MOD_ID = "c2me_extras";
    public static final Logger LOGGER = LoggerFactory.getLogger("C2ME Extras");

    public C2MEExtras() {
        // Nothing to do here: the Sodium page is registered by Sodium itself
        // through the "sodium:config_api_user" mod property.
    }
}

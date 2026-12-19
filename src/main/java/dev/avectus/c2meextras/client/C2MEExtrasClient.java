package dev.avectus.c2meextras.client;

import dev.avectus.c2meextras.C2MEExtras;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/** Adds a "Config" button to C2ME and C2ME Extras in the mod list that opens the C2ME options page. */
@Mod(value = C2MEExtras.MOD_ID, dist = Dist.CLIENT)
public final class C2MEExtrasClient {

    public C2MEExtrasClient(ModContainer container) {
        if (!ModList.get().isLoaded("sodium")) return;
        IConfigScreenFactory factory = (mod, parent) -> C2MEConfigScreen.create(parent);
        container.registerExtensionPoint(IConfigScreenFactory.class, factory);
        ModList.get().getModContainerById("c2me").ifPresent(c2me -> {
            // only if C2ME doesn't already provide its own config screen
            if (c2me.getCustomExtension(IConfigScreenFactory.class).isEmpty()) {
                c2me.registerExtensionPoint(IConfigScreenFactory.class, factory);
            }
        });
    }
}

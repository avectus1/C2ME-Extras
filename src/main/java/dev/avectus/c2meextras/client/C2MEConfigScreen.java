package dev.avectus.c2meextras.client;

import dev.avectus.c2meextras.C2MEExtras;
import net.caffeinemc.mods.sodium.client.config.ConfigManager;
import net.caffeinemc.mods.sodium.client.config.structure.ModOptions;
import net.caffeinemc.mods.sodium.client.config.structure.OptionPage;
import net.caffeinemc.mods.sodium.client.config.structure.Page;
import net.caffeinemc.mods.sodium.client.gui.VideoSettingsScreen;
import net.minecraft.client.gui.screens.Screen;

/**
 * Opens Sodium's video settings on the C2ME page. Used by the "Config" button of
 * C2ME and C2ME Extras in the mod list. Uses Sodium internals, so if anything
 * changes it falls back to opening Sodium's settings normally.
 */
public final class C2MEConfigScreen {
    private C2MEConfigScreen() {
    }

    public static Screen create(Screen parent) {
        try {
            if (ConfigManager.CONFIG != null) {
                for (ModOptions options : ConfigManager.CONFIG.getModOptions()) {
                    if (!C2MEExtras.MOD_ID.equals(options.configId())) continue;
                    for (Page page : options.pages()) {
                        if (page instanceof OptionPage optionPage) {
                            return VideoSettingsScreen.createScreen(parent, optionPage);
                        }
                    }
                }
            }
        } catch (Throwable t) {
            C2MEExtras.LOGGER.debug("Could not open the C2ME page directly", t);
        }
        return VideoSettingsScreen.createScreen(parent);
    }
}

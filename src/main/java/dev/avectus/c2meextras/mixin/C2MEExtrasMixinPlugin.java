package dev.avectus.c2meextras.mixin;

import net.neoforged.fml.loading.LoadingModList;
import net.neoforged.fml.loading.moddiscovery.ModFileInfo;
import net.neoforged.neoforgespi.language.IModInfo;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/** Only applies a compat mixin when its mod is installed. */
public final class C2MEExtrasMixinPlugin implements IMixinConfigPlugin {
    private static final String COMPAT = "dev.avectus.c2meextras.mixin.compat.";

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.startsWith(COMPAT)) {
            String modId = mixinClassName.substring(COMPAT.length()).split("\\.")[0];
            if (!isLoaded(modId)) return false;
            if (modId.equals("environmental")) {
                // Environmental 5.1.0+ keeps the Pine Barrens data per call; only older versions need the lock
                return versionBelow("environmental", "5.1.0");
            }
            return true;
        }
        return true;
    }

    private static boolean isLoaded(String modId) {
        LoadingModList list = LoadingModList.get();
        return list != null && list.getModFileById(modId) != null;
    }

    private static boolean versionBelow(String modId, String version) {
        try {
            ModFileInfo file = LoadingModList.get().getModFileById(modId);
            for (IModInfo mod : file.getMods()) {
                if (mod.getModId().equals(modId)) {
                    return mod.getVersion().compareTo(new DefaultArtifactVersion(version)) < 0;
                }
            }
        } catch (Throwable ignored) {
        }
        return true; // unknown version: keep the safe behavior
    }

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}

package dev.avectus.c2meextras.mixin.compat.industrialupgrade;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * C2ME-neoforge#43. WorldGenGas.gasMap is a static HashMap written by gas
 * placement on worldgen threads and read/iterated on the server thread (gas
 * turbines, gas sensor, saved data). Make it a ConcurrentHashMap.
 */
@Pseudo
@Mixin(targets = "com.denfop.world.WorldGenGas")
public abstract class WorldGenGasMapMixin {
    @Shadow(remap = false)
    public static Map<Object, Object> gasMap;

    @Inject(method = "<clinit>", at = @At("RETURN"), require = 0)
    private static void c2me_extras$concurrentGasMap(CallbackInfo ci) {
        if (gasMap != null && !(gasMap instanceof ConcurrentHashMap)) {
            gasMap = new ConcurrentHashMap<>(gasMap);
        }
    }
}

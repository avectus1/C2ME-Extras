package dev.avectus.c2meextras.mixin.compat.industrialupgrade;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collections;
import java.util.LinkedList;
import java.util.List;

/**
 * C2ME-neoforge#43. WorldGenVolcano.generatorVolcanoList is a static LinkedList:
 * volcano placement appends to it from worldgen threads while the server thread
 * polls it every tick (isEmpty/get(0)/remove(0)). Only the server thread removes,
 * so a synchronized list is enough to stop it from getting corrupted.
 */
@Pseudo
@Mixin(targets = "com.denfop.world.WorldGenVolcano")
public abstract class WorldGenVolcanoListMixin {
    @Shadow(remap = false)
    public static List<Object> generatorVolcanoList;

    @Inject(method = "<clinit>", at = @At("RETURN"), require = 0)
    private static void c2me_extras$synchronizedVolcanoList(CallbackInfo ci) {
        if (generatorVolcanoList != null) {
            generatorVolcanoList = Collections.synchronizedList(new LinkedList<>(generatorVolcanoList));
        }
    }
}

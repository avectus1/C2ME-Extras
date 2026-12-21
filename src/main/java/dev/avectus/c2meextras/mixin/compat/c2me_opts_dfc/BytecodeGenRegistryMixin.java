package dev.avectus.c2meextras.mixin.compat.c2me_opts_dfc;

import com.ishland.c2me.opts.dfc.common.gen.jvm.BytecodeGenRegistry;
import dev.avectus.c2meextras.compat.dfc.ExtraDfcEmitters;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds the code generators for the extra nodes right after C2ME registers its own. */
@Mixin(value = BytecodeGenRegistry.class, remap = false)
public abstract class BytecodeGenRegistryMixin {

    @Inject(method = "<clinit>", at = @At("RETURN"), require = 0)
    private static void c2me_extras$registerExtraEmitters(CallbackInfo ci) {
        ExtraDfcEmitters.registerBytecode();
    }
}

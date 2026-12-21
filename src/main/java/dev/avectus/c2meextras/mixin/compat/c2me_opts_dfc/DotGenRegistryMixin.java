package dev.avectus.c2meextras.mixin.compat.c2me_opts_dfc;

import com.ishland.c2me.opts.dfc.common.gen.dot.DotGenRegistry;
import dev.avectus.c2meextras.compat.dfc.ExtraDfcEmitters;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** C2ME also walks every node when it writes its debug graphs, so the extra nodes need an entry there too. */
@Mixin(value = DotGenRegistry.class, remap = false)
public abstract class DotGenRegistryMixin {

    @Inject(method = "<clinit>", at = @At("RETURN"), require = 0)
    private static void c2me_extras$registerExtraDot(CallbackInfo ci) {
        ExtraDfcEmitters.registerDot();
    }
}

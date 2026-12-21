package dev.avectus.c2meextras.mixin.compat.c2me_opts_dfc;

import com.ishland.c2me.opts.dfc.common.ast.McToAst;
import dev.avectus.c2meextras.compat.dfc.ExtraDfcBindings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds the extra mod density functions right after C2ME registers its own. */
@Mixin(value = McToAst.class, remap = false)
public abstract class McToAstMixin {

    @Inject(method = "<clinit>", at = @At("RETURN"), require = 0)
    private static void c2me_extras$registerExtraFunctions(CallbackInfo ci) {
        ExtraDfcBindings.register();
    }
}

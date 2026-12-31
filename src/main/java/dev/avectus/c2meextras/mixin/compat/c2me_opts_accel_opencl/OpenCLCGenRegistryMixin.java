package dev.avectus.c2meextras.mixin.compat.c2me_opts_accel_opencl;

import dev.avectus.c2meextras.compat.opencl.OpenCLExtraEmitters;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds the missing OpenCL emitters right after the module registers its own (C2ME-neoforge#106). */
@Pseudo
@Mixin(targets = "com.ishland.c2me.opts.accel.opencl.common.compiler.OpenCLCGenRegistry")
public abstract class OpenCLCGenRegistryMixin {

    @Inject(method = "<clinit>", at = @At("RETURN"), require = 0)
    private static void c2me_extras$registerMissingEmitters(CallbackInfo ci) {
        OpenCLExtraEmitters.register();
        dev.avectus.c2meextras.compat.opencl.LithostitchedOpenCLEmitters.register();
        dev.avectus.c2meextras.compat.opencl.FastNoiseOpenCLEmitter.register();
        dev.avectus.c2meextras.compat.dfc.ExtraDfcEmitters.registerOpenCL();
    }
}

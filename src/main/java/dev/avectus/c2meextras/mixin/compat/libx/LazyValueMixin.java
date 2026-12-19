package dev.avectus.c2meextras.mixin.compat.libx;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/**
 * From FastChunkGen. LibX's LazyValue.get() is not synchronized: two worldgen threads
 * can both see the supplier, both run it, and one can read the supplier field right
 * after the other set it to null, which throws a NullPointerException. LibX mods use
 * LazyValue for registry lookups inside their features, so this shows up with C2ME.
 */
@Pseudo
@Mixin(targets = "org.moddingx.libx.util.lazy.LazyValue")
public abstract class LazyValueMixin {

    @WrapMethod(method = "get", require = 0)
    private Object c2me_extras$resolveOnce(Operation<Object> original) {
        synchronized (this) {
            return original.call();
        }
    }
}

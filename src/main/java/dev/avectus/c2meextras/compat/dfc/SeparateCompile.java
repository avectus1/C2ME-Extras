package dev.avectus.c2meextras.compat.dfc;

import com.ishland.c2me.opts.dfc.common.gen.jvm.BytecodeGen;
import dev.avectus.c2meextras.C2MEExtras;
import net.minecraft.world.level.levelgen.DensityFunction;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Compiles the inner function of a mod density function that C2ME can't compile
 * itself (it keeps its own caches or does work C2ME has no node for).
 * <p>
 * The inner function gets its own C2ME compilation instead of joining the one in
 * progress: C2ME puts every root of a compilation in one class and copies all of
 * them whenever it instantiates that class, so a root reachable from inside
 * another root of the same class would make that copy loop forever.
 */
public final class SeparateCompile {
    private static final AtomicInteger NAMES = new AtomicInteger();

    private SeparateCompile() {
    }

    public static DensityFunction compile(DensityFunction inner) {
        try {
            BytecodeGen.Context ctx = BytecodeGen.initContext();
            DensityFunction compiled = ctx.compileDelayed("c2me_extras_inner_" + NAMES.getAndIncrement(), inner);
            BytecodeGen.finalizeCompilation(ctx);
            return compiled;
        } catch (Throwable t) {
            C2MEExtras.LOGGER.warn("Could not compile an inner density function, running it as is", t);
            return inner;
        }
    }
}

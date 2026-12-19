package dev.avectus.c2meextras.mixin.compat.c2me_base;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.avectus.c2meextras.C2MEConfigFile;
import dev.avectus.c2meextras.C2MEExtras;
import net.neoforged.fml.loading.LoadingModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * C2ME-neoforge#17. With Distant Horizons, C2ME's worker threads and DH's own
 * LOD threads both try to use every core, which pins the CPU and causes FPS drops
 * and stutters while chunks generate. The fix recommended in that issue is to set
 * globalExecutorParallelism to half of C2ME's default. Do that automatically, only
 * when Distant Horizons is installed and the user left the option on "default".
 */
@Pseudo
@Mixin(targets = "com.ishland.c2me.base.common.GlobalExecutors")
public abstract class GlobalExecutorsParallelismMixin {

    @ModifyExpressionValue(
            method = "<clinit>",
            at = @At(value = "FIELD", target = "Lcom/ishland/c2me/base/ModuleEntryPoint;globalExecutorParallelism:J"),
            require = 0
    )
    private static long c2me_extras$shareCoresWithDistantHorizons(long parallelism) {
        try {
            LoadingModList mods = LoadingModList.get();
            if (mods == null || mods.getModFileById("distanthorizons") == null) return parallelism;
            if (C2MEConfigFile.isExplicit("globalExecutorParallelism")) return parallelism;
            long reduced = Math.max(1L, (parallelism + 1) / 2);
            C2MEExtras.LOGGER.info("Distant Horizons detected: using {} C2ME worker threads instead of {} so both mods share the CPU "
                    + "(set globalExecutorParallelism in c2me.toml to choose your own value)", reduced, parallelism);
            return reduced;
        } catch (Throwable t) {
            return parallelism;
        }
    }
}

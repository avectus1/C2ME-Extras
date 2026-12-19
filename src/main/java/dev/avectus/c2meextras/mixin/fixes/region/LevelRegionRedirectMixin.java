package dev.avectus.c2meextras.mixin.fixes.region;

import dev.avectus.c2meextras.WorldGenRegionTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.RandomSupport;
import net.minecraft.world.level.levelgen.SingleThreadedRandomSource;
import net.minecraft.world.level.material.FluidState;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Ports of two FastChunkGen fixes for mods that use the real level during world
 * generation instead of the WorldGenLevel they were given:
 * <ul>
 * <li>region_redirect (0.51): a block or fluid read on the ServerLevel from a worldgen
 * thread would ask the server thread for the chunk and block the worker (stalls or
 * deadlocks with C2ME). If the position is inside the region being generated on this
 * thread, read it from the region instead.</li>
 * <li>Level.getRandom off-thread: the level's random is single-threaded, so mods
 * calling it from worldgen threads crash with "LegacyRandomSource from multiple
 * threads". Off the level's own thread, hand out a per-thread random instead.</li>
 * </ul>
 * Both only change behavior off the level's own thread.
 */
@Mixin(Level.class)
public abstract class LevelRegionRedirectMixin {
    @Shadow
    @Final
    private Thread thread;

    @Unique
    private static final ThreadLocal<RandomSource> c2me_extras$OFF_THREAD_RANDOM =
            ThreadLocal.withInitial(() -> new SingleThreadedRandomSource(RandomSupport.generateUniqueSeed()));

    @Inject(method = "getBlockState", at = @At("HEAD"), cancellable = true, require = 0)
    private void c2me_extras$blockStateFromRegion(BlockPos pos, CallbackInfoReturnable<BlockState> cir) {
        WorldGenRegion region = this.c2me_extras$regionFor(pos);
        if (region != null) {
            cir.setReturnValue(region.getBlockState(pos));
        }
    }

    @Inject(method = "getFluidState", at = @At("HEAD"), cancellable = true, require = 0)
    private void c2me_extras$fluidStateFromRegion(BlockPos pos, CallbackInfoReturnable<FluidState> cir) {
        WorldGenRegion region = this.c2me_extras$regionFor(pos);
        if (region != null) {
            cir.setReturnValue(region.getFluidState(pos));
        }
    }

    @Inject(method = "getRandom", at = @At("HEAD"), cancellable = true, require = 0)
    private void c2me_extras$offThreadRandom(CallbackInfoReturnable<RandomSource> cir) {
        if (this.thread != null && Thread.currentThread() != this.thread) {
            cir.setReturnValue(c2me_extras$OFF_THREAD_RANDOM.get());
        }
    }

    @Unique
    private @Nullable WorldGenRegion c2me_extras$regionFor(BlockPos pos) {
        if (!WorldGenRegionTracker.anyActive()) return null;
        if (Thread.currentThread() == this.thread) return null;
        if (!((Object) this instanceof ServerLevel)) return null;
        WorldGenRegion region = WorldGenRegionTracker.current();
        if (region == null || region.getLevel() != (Object) this) return null;
        if (!region.hasChunk(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()))) return null;
        return region;
    }
}

package dev.avectus.c2meextras.mixin.fixes.height;

import dev.avectus.c2meextras.worldgen.BaseHeightCache;
import net.minecraft.world.level.levelgen.RandomState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Gives every RandomState its own base height cache. */
@Mixin(RandomState.class)
public abstract class RandomStateHeightCacheMixin implements BaseHeightCache.Holder {
    @Unique
    private final BaseHeightCache c2me_extras$heightCache = new BaseHeightCache();

    @Override
    public BaseHeightCache c2me_extras$heightCache() {
        return this.c2me_extras$heightCache;
    }
}

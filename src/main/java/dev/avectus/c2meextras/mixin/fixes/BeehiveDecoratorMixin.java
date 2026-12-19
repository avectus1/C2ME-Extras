package dev.avectus.c2meextras.mixin.fixes;

import net.minecraft.world.level.levelgen.feature.treedecorators.BeehiveDecorator;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * From FastChunkGen. Vanilla BeehiveDecorator reads logs().get(0) without checking
 * that the tree has logs, so a modded tree with no logs crashes world generation
 * with an IndexOutOfBoundsException. A tree without logs has nowhere to put a nest,
 * so just skip it.
 */
@Mixin(BeehiveDecorator.class)
public abstract class BeehiveDecoratorMixin {

    @Inject(method = "place", at = @At("HEAD"), cancellable = true, require = 0)
    private void c2me_extras$skipTreesWithoutLogs(TreeDecorator.Context context, CallbackInfo ci) {
        if (context.logs().isEmpty()) {
            ci.cancel();
        }
    }
}

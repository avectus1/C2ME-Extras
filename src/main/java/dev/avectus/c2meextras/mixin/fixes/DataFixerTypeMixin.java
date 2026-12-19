package dev.avectus.c2meextras.mixin.fixes;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.datafixers.TypeRewriteRule;
import com.mojang.datafixers.types.Type;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * From FastChunkGen. DataFixerUpper's Type.rewrite puts a pending future in
 * PENDING_REWRITE_CACHE before computing a rewrite, and other threads that need the
 * same rewrite wait on it. If the rewrite throws, the future is never completed or
 * removed, so every later chunk upgrade that needs it (C2ME upgrades old chunks on
 * many threads) waits forever. Release the future with the error instead.
 */
@Mixin(value = Type.class, remap = false)
public abstract class DataFixerTypeMixin {
    @Shadow
    @Final
    private static Map<?, ?> PENDING_REWRITE_CACHE;

    @WrapOperation(
            method = "rewrite(Lcom/mojang/datafixers/TypeRewriteRule;Lcom/mojang/datafixers/functions/PointFreeRule;)Ljava/util/Optional;",
            at = @At(value = "INVOKE", target = "Lcom/mojang/datafixers/TypeRewriteRule;rewrite(Lcom/mojang/datafixers/types/Type;)Ljava/util/Optional;"),
            require = 0
    )
    private Optional<?> c2me_extras$releaseOnRuleFailure(TypeRewriteRule rule, Type<?> type, Operation<Optional<?>> original,
                                                        @Local CompletableFuture<?> pending) {
        try {
            return original.call(rule, type);
        } catch (RuntimeException | Error e) {
            c2me_extras$release(pending, e);
            throw e;
        }
    }

    @WrapOperation(
            method = "rewrite(Lcom/mojang/datafixers/TypeRewriteRule;Lcom/mojang/datafixers/functions/PointFreeRule;)Ljava/util/Optional;",
            at = @At(value = "INVOKE", target = "Ljava/util/Optional;flatMap(Ljava/util/function/Function;)Ljava/util/Optional;"),
            require = 0
    )
    private Optional<?> c2me_extras$releaseOnFlatMapFailure(Optional<?> optional, Function<?, ?> mapper, Operation<Optional<?>> original,
                                                           @Local CompletableFuture<?> pending) {
        try {
            return original.call(optional, mapper);
        } catch (RuntimeException | Error e) {
            c2me_extras$release(pending, e);
            throw e;
        }
    }

    @Unique
    private static void c2me_extras$release(CompletableFuture<?> pending, Throwable error) {
        if (pending == null || pending.isDone()) return;
        PENDING_REWRITE_CACHE.values().remove(pending);
        pending.completeExceptionally(error);
    }
}

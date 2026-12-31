package dev.avectus.c2meextras.mixin.fixes;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;

/**
 * Item frames, paintings and leash knots in structure templates keep the block
 * position they had where the template was built (TileX/Y/Z). When a structure is
 * placed, the entity is created from that data before vanilla moves it to its real
 * spot, so every placement logs "Block-attached entity at invalid position" with the
 * template author's coordinates. The entity ends up in the same place either way.
 * <p>
 * This writes the real, already transformed block position into the copied data
 * first, so the entity is created where it belongs and nothing is logged.
 */
@Mixin(StructureTemplate.class)
public abstract class StructureTemplateAttachedEntityMixin {

    @WrapOperation(method = "addEntitiesToWorld",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplate;createEntityIgnoreException(Lnet/minecraft/world/level/ServerLevelAccessor;Lnet/minecraft/nbt/CompoundTag;)Ljava/util/Optional;"),
            require = 0)
    private Optional<Entity> c2me_extras$fixAttachedPosition(ServerLevelAccessor level, CompoundTag tag, Operation<Optional<Entity>> original,
                                                            @Local(ordinal = 1) BlockPos blockPos) {
        if (tag != null && blockPos != null && tag.contains("TileX") && tag.contains("TileY") && tag.contains("TileZ")) {
            tag.putInt("TileX", blockPos.getX());
            tag.putInt("TileY", blockPos.getY());
            tag.putInt("TileZ", blockPos.getZ());
        }
        return original.call(level, tag);
    }
}

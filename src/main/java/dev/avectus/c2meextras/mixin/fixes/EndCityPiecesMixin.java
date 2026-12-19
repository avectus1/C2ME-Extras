package dev.avectus.c2meextras.mixin.fixes;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.structures.EndCityPieces;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.util.List;

/**
 * From FastChunkGen. EndCityPieces keeps "has this city already got a ship" in a
 * static field of the shared TOWER_BRIDGE_GENERATOR. When two End cities are laid
 * out at the same time on different threads they reset and set each other's flag,
 * so a city can end up with no ship or with two. City layouts are rare and quick,
 * so building them one at a time costs nothing noticeable.
 */
@Mixin(EndCityPieces.class)
public abstract class EndCityPiecesMixin {
    @Unique
    private static final Object c2me_extras$LAYOUT_LOCK = new Object();

    @WrapMethod(method = "startHouseTower", require = 0)
    private static void c2me_extras$oneCityAtATime(StructureTemplateManager templates, BlockPos pos, Rotation rotation,
                                                  List<StructurePiece> pieces, RandomSource random, Operation<Void> original) {
        synchronized (c2me_extras$LAYOUT_LOCK) {
            original.call(templates, pos, rotation, pieces, random);
        }
    }
}

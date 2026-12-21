package dev.avectus.c2meextras.compat.dfc;

import com.ishland.c2me.opts.dfc.common.ast.AstNode;
import com.ishland.c2me.opts.dfc.common.ast.AstTransformer;
import net.minecraft.util.Mth;

/**
 * Enderscape's "distance_from_center_gradient": horizontal distance from 0,0,
 * mapped from [minDistance, maxDistance] to [fromValue, toValue] and clamped.
 */
public record DistanceGradientNode(int minDistance, int maxDistance, double fromValue, double toValue) implements AstNode {

    /** Same math as Enderscape, including its float distance, so terrain is identical. */
    public static double compute(int x, int z, int minDistance, int maxDistance, double fromValue, double toValue) {
        float fx = x;
        float fz = z;
        float distance = Mth.sqrt(fx * fx + fz * fz);
        return Mth.clampedMap((double) distance, (double) minDistance, (double) maxDistance, fromValue, toValue);
    }

    @Override
    public AstNode[] getChildren() {
        return new AstNode[0];
    }

    @Override
    public AstNode transform(AstTransformer transformer) {
        return transformer.transform(this);
    }

    // The values are baked into the generated code, so only identical nodes may share it.
    @Override
    public boolean relaxedEquals(AstNode other) {
        return this.equals(other);
    }

    @Override
    public int relaxedHashCode() {
        return this.hashCode();
    }
}

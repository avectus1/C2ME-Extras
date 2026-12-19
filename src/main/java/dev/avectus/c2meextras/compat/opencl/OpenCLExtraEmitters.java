package dev.avectus.c2meextras.compat.opencl;

import com.ishland.c2me.opts.dfc.common.ast.unary.AbstractUnaryNode;
import com.ishland.c2me.opts.dfc.common.ast.unary.CeilNode;
import com.ishland.c2me.opts.dfc.common.ast.unary.CosNode;
import com.ishland.c2me.opts.dfc.common.ast.unary.FloorNode;
import com.ishland.c2me.opts.dfc.common.ast.unary.SinNode;
import com.ishland.c2me.opts.dfc.common.ast.unary.SqrtNode;
import com.ishland.c2me.opts.dfc.common.gen.meta.ValuesMethodDefF64;
import com.ishland.c2me.opts.dfc.common.gen.opencl.OpenCLCEmitter;
import com.ishland.c2me.opts.dfc.common.gen.opencl.OpenCLCGenData;
import com.ishland.c2me.opts.dfc.common.gen.opencl.OpenCLCGenFunctionContext;
import dev.avectus.c2meextras.C2MEExtras;

/**
 * C2ME-neoforge#106. C2ME's density function compiler turns Lithostitched's
 * sin/cos/sqrt functions (used by Lithosphere 1.9+) and floor/ceil into
 * Sin/Cos/Sqrt/Floor/CeilNode, but the OpenCL module has no emitter for them, so
 * OpenCL codegen throws "Unknown class ... SinNode" and the world can't load.
 * <p>
 * These work like the module's own unary emitters (compute the operand into a
 * double variable, then apply the function) and use the same functions as the
 * CPU path (java.lang.Math.sin, cos, sqrt, floor, ceil).
 * <p>
 * Only uses the DFC module's API, because the OpenCL module itself is compiled
 * for a newer Java version than this addon.
 */
public final class OpenCLExtraEmitters {
    private OpenCLExtraEmitters() {
    }

    public static void register() {
        register(SinNode.class, "sin");
        register(CosNode.class, "cos");
        register(SqrtNode.class, "sqrt");
        register(FloorNode.class, "floor");
        register(CeilNode.class, "ceil");
    }

    private static <T extends AbstractUnaryNode> void register(Class<T> node, String function) {
        try {
            OpenCLCGenData.REGISTRY.registerExactMatch(node, new MathFunctionEmitter<T>(function));
        } catch (IllegalArgumentException alreadyRegistered) {
            // a newer C2ME OpenCL module already handles it
        } catch (Throwable t) {
            C2MEExtras.LOGGER.warn("Could not add the OpenCL emitter for {}", node.getSimpleName(), t);
        }
    }

    private record MathFunctionEmitter<T extends AbstractUnaryNode>(String function) implements OpenCLCEmitter<T> {
        @Override
        public String doCLGen(T node, OpenCLCGenFunctionContext context, String resultVar) {
            ValuesMethodDefF64 operand = context.newVarF64(node.operand);
            return resultVar + " = " + this.function + "(" + context.getDelegateVar(operand) + ");\n";
        }
    }
}

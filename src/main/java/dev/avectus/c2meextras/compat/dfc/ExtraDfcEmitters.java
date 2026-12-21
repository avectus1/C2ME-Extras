package dev.avectus.c2meextras.compat.dfc;

import com.ishland.c2me.opts.dfc.common.gen.dot.DotEmitter;
import com.ishland.c2me.opts.dfc.common.gen.dot.DotGenRegistry;
import com.ishland.c2me.opts.dfc.common.gen.jvm.BytecodeEmitter;
import com.ishland.c2me.opts.dfc.common.gen.jvm.BytecodeGen;
import com.ishland.c2me.opts.dfc.common.gen.jvm.BytecodeGenRegistry;
import com.ishland.c2me.opts.dfc.common.gen.opencl.OpenCLCEmitter;
import com.ishland.c2me.opts.dfc.common.gen.opencl.OpenCLCGenData;
import dev.avectus.c2meextras.C2MEExtras;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.InstructionAdapter;

/** Code generators for the nodes added by {@link ExtraDfcBindings}. */
public final class ExtraDfcEmitters {
    private ExtraDfcEmitters() {
    }

    public static void registerBytecode() {
        try {
            BytecodeGenRegistry.REGISTRY.registerExactMatch(DistanceGradientNode.class, DistanceGradientEmitter.INSTANCE);
        } catch (Throwable t) {
            C2MEExtras.LOGGER.warn("Could not register the extra density function compilers", t);
        }
    }

    /** Graph dump used by C2ME's debug output. */
    public static void registerDot() {
        try {
            DotGenRegistry.REGISTRY.registerExactMatch(DistanceGradientNode.class, (DotEmitter<DistanceGradientNode>) (node, ctx, builder) ->
                    builder.boxShape().label("DistanceFromCenterGradient[" + node.minDistance() + ".." + node.maxDistance()
                            + " -> " + node.fromValue() + ".." + node.toValue() + "]").build());
        } catch (IllegalArgumentException alreadyRegistered) {
            // nothing to do
        } catch (Throwable t) {
            C2MEExtras.LOGGER.warn("Could not register the debug graph output for the extra density functions", t);
        }
    }

    /** The OpenCL module can't run Java code, so these fall back the same way C2ME's DelegateNode does. */
    public static void registerOpenCL() {
        try {
            var registry = OpenCLCGenData.REGISTRY;
            registry.registerExactMatch(DistanceGradientNode.class, (OpenCLCEmitter<DistanceGradientNode>) (node, ctx, var) -> {
                throw new UnsupportedOperationException("Unsupported density function type: distance_from_center_gradient");
            });
        } catch (IllegalArgumentException alreadyRegistered) {
            // nothing to do
        } catch (Throwable t) {
            C2MEExtras.LOGGER.warn("Could not register the OpenCL fallbacks for the extra density functions", t);
        }
    }

    /** Calls {@link DistanceGradientNode#compute} with the block x/z and the node's values as constants. */
    static final class DistanceGradientEmitter implements BytecodeEmitter<DistanceGradientNode> {
        static final DistanceGradientEmitter INSTANCE = new DistanceGradientEmitter();

        @Override
        public void doBytecodeGenSingle(DistanceGradientNode node, BytecodeGen.Context ctx, InstructionAdapter m, BytecodeGen.Context.LocalVarConsumer locals) {
            m.load(1, Type.INT_TYPE); // blockX
            m.load(3, Type.INT_TYPE); // blockZ
            m.iconst(node.minDistance());
            m.iconst(node.maxDistance());
            m.dconst(node.fromValue());
            m.dconst(node.toValue());
            m.invokestatic(Type.getInternalName(DistanceGradientNode.class), "compute", "(IIIIDD)D", false);
            m.areturn(Type.DOUBLE_TYPE);
        }

        @Override
        public void doBytecodeGenMulti(DistanceGradientNode node, BytecodeGen.Context ctx, InstructionAdapter m, BytecodeGen.Context.LocalVarConsumer locals) {
            ctx.delegateAllToSingle(m, locals, node);
            m.areturn(Type.VOID_TYPE);
        }
    }
}

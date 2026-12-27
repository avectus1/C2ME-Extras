package dev.avectus.c2meextras.compat.opencl;

import com.ishland.c2me.opts.dfc.common.ast.AstNode;
import com.ishland.c2me.opts.dfc.common.ast.integration.lithostitched.misc.MixNode;
import com.ishland.c2me.opts.dfc.common.ast.integration.lithostitched.misc.RepositionNode;
import com.ishland.c2me.opts.dfc.common.ast.integration.lithostitched.misc.SelectNode;
import com.ishland.c2me.opts.dfc.common.gen.meta.ValuesMethodDefF64;
import com.ishland.c2me.opts.dfc.common.gen.opencl.OpenCLCEmitter;
import com.ishland.c2me.opts.dfc.common.gen.opencl.OpenCLCGenData;
import com.ishland.c2me.opts.dfc.common.gen.opencl.OpenCLCGenFunctionContext;
import dev.avectus.c2meextras.C2MEExtras;

/**
 * OpenCL emitters for the Lithostitched density functions that C2ME's compiler
 * supports on the CPU but its OpenCL module doesn't: shift (RepositionNode), mix
 * and select. Without them, creating a world with OpenCL acceleration on crashes
 * with "OpenCL codegen failed ... Unknown class ... RepositionNode" (or MixNode /
 * SelectNode) unless allowIncompatibilityFallback is enabled.
 * <p>
 * Each one does exactly what C2ME's own CPU code for the node does, so terrain is
 * the same with and without OpenCL.
 */
public final class LithostitchedOpenCLEmitters {
    private LithostitchedOpenCLEmitters() {
    }

    public static void register() {
        register(RepositionNode.class, LithostitchedOpenCLEmitters::reposition);
        register(MixNode.class, LithostitchedOpenCLEmitters::mix);
        register(SelectNode.class, LithostitchedOpenCLEmitters::select);
    }

    private static <T extends AstNode> void register(Class<T> node, OpenCLCEmitter<T> emitter) {
        try {
            OpenCLCGenData.REGISTRY.registerExactMatch(node, emitter);
        } catch (IllegalArgumentException alreadyRegistered) {
            // a newer C2ME OpenCL module already handles it
        } catch (Throwable t) {
            C2MEExtras.LOGGER.warn("Could not add the OpenCL emitter for {}", node.getSimpleName(), t);
        }
    }

    /** Calls the node's own function only when this branch is taken, like the CPU code does. */
    private static String call(OpenCLCGenFunctionContext ctx, AstNode node, OpenCLCGenFunctionContext.FunctionVariant variant) {
        ValuesMethodDefF64 method = ctx.getGlobalContext().newMethodF64(node, variant);
        return ctx.getGlobalContext().callDelegate(method);
    }

    /**
     * Lithostitched shift: evaluates the input at another position. The new block
     * position is the double coordinates cast to int the way Java's (int) cast does
     * (toward zero, saturating, NaN to 0), as in C2ME's CPU code. The input runs
     * uncached, because OpenCL's caches are laid out for the current position.
     */
    private static String reposition(RepositionNode node, OpenCLCGenFunctionContext ctx, String resultVar) {
        String x = ctx.getDelegateVar(ctx.newVarF64(node.inputX));
        String y = ctx.getDelegateVar(ctx.newVarF64(node.inputY));
        String z = ctx.getDelegateVar(ctx.newVarF64(node.inputZ));
        String call = call(ctx, node.input, OpenCLCGenFunctionContext.FunctionVariant.UNCACHED);
        if (!call.endsWith("(ctx)")) {
            // a constant: position doesn't matter
            return resultVar + " = " + call + ";\n";
        }
        String moved = ctx.nextVarName();
        return "{\n"
                + "    const sample_int32_ctx_t " + moved + " = make_sample_int32_ctx(ctx.const_data, ctx.rw_data, "
                + "convert_int_sat_rtz(" + x + "), convert_int_sat_rtz(" + y + "), convert_int_sat_rtz(" + z + "), ctx.sample_flags);\n"
                + "    " + resultVar + " = " + call.substring(0, call.length() - "(ctx)".length()) + "(" + moved + ");\n"
                + "}\n";
    }

    /** Lithostitched mix: argument1 at input <= 0, argument2 at input >= 1, linear blend in between. */
    private static String mix(MixNode node, OpenCLCGenFunctionContext ctx, String resultVar) {
        String v = ctx.getDelegateVar(ctx.newVarF64(node.input));
        String a1 = call(ctx, node.argument1, ctx.getVariant());
        String a2 = call(ctx, node.argument2, ctx.getVariant());
        return "if (" + v + " <= 0.0) {\n"
                + "    " + resultVar + " = " + a1 + ";\n"
                + "} else if (" + v + " >= 1.0) {\n"
                + "    " + resultVar + " = " + a2 + ";\n"
                + "} else {\n"
                + "    " + resultVar + " = " + a1 + " * (1.0 - " + v + ") + " + a2 + " * " + v + ";\n"
                + "}\n";
    }

    /** Lithostitched select: the first function whose [min, max] range holds the input, else the fallback. */
    private static String select(SelectNode node, OpenCLCGenFunctionContext ctx, String resultVar) {
        String v = ctx.getDelegateVar(ctx.newVarF64(node.input));
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < node.functions.length; i++) {
            sb.append(i == 0 ? "if (" : "} else if (")
                    .append(v).append(" >= ").append(literal(node.mins[i]))
                    .append(" && ").append(v).append(" <= ").append(literal(node.maxs[i]))
                    .append(") {\n")
                    .append("    ").append(resultVar).append(" = ").append(call(ctx, node.functions[i], ctx.getVariant())).append(";\n");
        }
        String fallback = resultVar + " = " + call(ctx, node.fallback, ctx.getVariant()) + ";\n";
        if (node.functions.length == 0) return fallback;
        sb.append("} else {\n    ").append(fallback).append("}\n");
        return sb.toString();
    }

    /** Exact double literal, like C2ME's OpenCL module writes them. */
    private static String literal(double value) {
        if (Double.isNaN(value)) return "NAN";
        if (Double.isInfinite(value)) return value > 0 ? "INFINITY" : "-INFINITY";
        return Double.toHexString(value);
    }
}

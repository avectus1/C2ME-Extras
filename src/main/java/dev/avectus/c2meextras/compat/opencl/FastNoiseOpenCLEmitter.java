package dev.avectus.c2meextras.compat.opencl;

import com.ishland.c2me.opts.dfc.common.ast.integration.lithostitched.misc.GenericFastNoiseNode;
import com.ishland.c2me.opts.dfc.common.gen.opencl.OpenCLCEmitter;
import com.ishland.c2me.opts.dfc.common.gen.opencl.OpenCLCGenContext;
import com.ishland.c2me.opts.dfc.common.gen.opencl.OpenCLCGenData;
import com.ishland.c2me.opts.dfc.common.gen.opencl.OpenCLCGenFunctionContext;
import dev.avectus.c2meextras.C2MEExtras;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * OpenCL emitter for Lithostitched's fast_noise density function, so worlds that
 * use it no longer crash with "Unknown class ... GenericFastNoiseNode" when C2ME's
 * OpenCL acceleration is on.
 * <p>
 * It uses an OpenCL port of FastNoiseLite (assets/c2me_extras/opencl/fastnoiselite.cl)
 * that gives the same float result as Lithostitched's Java copy, checked bit for bit
 * against it for every noise type, fractal, cellular distance function and return
 * type. The noise settings are read from the config's own FNL instance, the same
 * object the CPU path samples.
 */
public final class FastNoiseOpenCLEmitter implements OpenCLCEmitter<GenericFastNoiseNode> {
    private static final String RESOURCE = "/assets/c2me_extras/opencl/fastnoiselite.cl";
    private static final Map<OpenCLCGenContext, Boolean> SOURCE_ADDED = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile String source;

    private FastNoiseOpenCLEmitter() {
    }

    public static void register() {
        try {
            OpenCLCGenData.REGISTRY.registerExactMatch(GenericFastNoiseNode.class, new FastNoiseOpenCLEmitter());
        } catch (IllegalArgumentException alreadyRegistered) {
            // a newer C2ME OpenCL module already handles it
        } catch (Throwable t) {
            C2MEExtras.LOGGER.warn("Could not add the OpenCL emitter for Lithostitched fast_noise", t);
        }
    }

    private static String source() {
        String s = source;
        if (s != null) return s;
        try (InputStream in = FastNoiseOpenCLEmitter.class.getResourceAsStream(RESOURCE)) {
            if (in == null) throw new IllegalStateException("missing " + RESOURCE);
            s = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("could not read " + RESOURCE, e);
        }
        source = s;
        return s;
    }

    /** The FNL settings of one fast_noise config, read from its live FNL instance. */
    private record Settings(int seed, float frequency, int noiseType, int transformType3D, int fractalType, int octaves,
                            float lacunarity, float gain, float weightedStrength, float pingPongStrength, float fractalBounding,
                            int cellularDistanceFunction, int cellularReturnType, float cellularJitterModifier) {

        static Settings read(Object config) throws ReflectiveOperationException {
            Object fnl = field(config.getClass(), "fnl").get(config);
            Class<?> c = fnl.getClass();
            return new Settings(
                    field(c, "mSeed").getInt(fnl),
                    field(c, "mFrequency").getFloat(fnl),
                    ordinal(field(c, "mNoiseType").get(fnl)),
                    ordinal(field(c, "mTransformType3D").get(fnl)),
                    ordinal(field(c, "mFractalType").get(fnl)),
                    field(c, "mOctaves").getInt(fnl),
                    field(c, "mLacunarity").getFloat(fnl),
                    field(c, "mGain").getFloat(fnl),
                    field(c, "mWeightedStrength").getFloat(fnl),
                    field(c, "mPingPongStrength").getFloat(fnl),
                    field(c, "mFractalBounding").getFloat(fnl),
                    ordinal(field(c, "mCellularDistanceFunction").get(fnl)),
                    ordinal(field(c, "mCellularReturnType").get(fnl)),
                    field(c, "mCellularJitterModifier").getFloat(fnl));
        }

        private static Field field(Class<?> type, String name) throws NoSuchFieldException {
            for (Class<?> t = type; t != null; t = t.getSuperclass()) {
                try {
                    Field f = t.getDeclaredField(name);
                    f.setAccessible(true);
                    return f;
                } catch (NoSuchFieldException ignored) {
                }
            }
            throw new NoSuchFieldException(type.getName() + "." + name);
        }

        private static int ordinal(Object e) {
            return ((Enum<?>) e).ordinal();
        }
    }

    @Override
    public String doCLGen(GenericFastNoiseNode node, OpenCLCGenFunctionContext ctx, String resultVar) {
        Settings s;
        try {
            s = Settings.read(node.config);
        } catch (Throwable t) {
            // Same result as before this emitter existed: C2ME's usual "unsupported" path.
            throw new UnsupportedOperationException("Could not read the Lithostitched fast_noise settings", t);
        }
        if (s.noiseType < 0 || s.noiseType > 5) {
            throw new UnsupportedOperationException("Unsupported Lithostitched fast_noise type " + s.noiseType);
        }

        OpenCLCGenContext global = ctx.getGlobalContext();
        if (SOURCE_ADDED.putIfAbsent(global, Boolean.TRUE) == null) {
            global.appendRaw(source());
        }

        String x = ctx.getDelegateVar(ctx.newVarF64(node.inputX));
        String y = ctx.getDelegateVar(ctx.newVarF64(node.inputY));
        String z = ctx.getDelegateVar(ctx.newVarF64(node.inputZ));
        String v = ctx.nextVarName();
        return "{\n"
                + "    c2mx_fnl_t " + v + ";\n"
                + "    " + v + ".seed = " + s.seed + ";\n"
                + "    " + v + ".frequency = " + f(s.frequency) + ";\n"
                + "    " + v + ".noiseType = " + s.noiseType + ";\n"
                + "    " + v + ".transformType3D = " + s.transformType3D + ";\n"
                + "    " + v + ".fractalType = " + s.fractalType + ";\n"
                + "    " + v + ".octaves = " + s.octaves + ";\n"
                + "    " + v + ".lacunarity = " + f(s.lacunarity) + ";\n"
                + "    " + v + ".gain = " + f(s.gain) + ";\n"
                + "    " + v + ".weightedStrength = " + f(s.weightedStrength) + ";\n"
                + "    " + v + ".pingPongStrength = " + f(s.pingPongStrength) + ";\n"
                + "    " + v + ".fractalBounding = " + f(s.fractalBounding) + ";\n"
                + "    " + v + ".cellularDistanceFunction = " + s.cellularDistanceFunction + ";\n"
                + "    " + v + ".cellularReturnType = " + s.cellularReturnType + ";\n"
                + "    " + v + ".cellularJitterModifier = " + f(s.cellularJitterModifier) + ";\n"
                + "    " + resultVar + " = (double) c2mx_fnl_GetNoise(&" + v + ", " + x + ", " + y + ", " + z + ");\n"
                + "}\n";
    }

    /** Exact float literal. */
    private static String f(float value) {
        if (Float.isNaN(value)) return "NAN";
        if (Float.isInfinite(value)) return value > 0 ? "INFINITY" : "-INFINITY";
        return Float.toHexString(value) + "f";
    }
}

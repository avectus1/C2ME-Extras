package dev.avectus.c2meextras.compat.dfc;

import com.ishland.c2me.opts.dfc.common.ast.AstEmitter;
import com.ishland.c2me.opts.dfc.common.ast.McToAst;
import com.ishland.c2me.opts.dfc.common.ast.misc.DelegateNode;
import dev.avectus.c2meextras.C2MEExtras;
import net.minecraft.world.level.levelgen.DensityFunction;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.Optional;

/**
 * Teaches C2ME's density function compiler about mod density functions it
 * currently skips ("Generating DelegateNode for type ..." in the log):
 * <ul>
 *   <li>Enderscape distance_from_center_gradient: compiled directly.</li>
 *   <li>Eternal Starlight SmoothedFunction: keeps its own column cache, but the
 *       function it smooths is compiled.</li>
 *   <li>Lithostitched Cellular: the cell noise runs as written, but its cell
 *       condition function is compiled.</li>
 * </ul>
 * Everything is looked up by reflection, so nothing happens if a mod is missing or
 * changes its classes.
 */
public final class ExtraDfcBindings {
    private static final java.util.concurrent.atomic.AtomicBoolean CELLULAR_PLAIN_LOGGED = new java.util.concurrent.atomic.AtomicBoolean();
    private static final java.util.concurrent.atomic.AtomicBoolean CELLULAR_COMPILED_LOGGED = new java.util.concurrent.atomic.AtomicBoolean();

    private ExtraDfcBindings() {
    }

    public static void register() {
        bindEnderscape();
        bindEternalStarlight();
        bindEternalStarlightSurfaceHeight();
        bindLithostitched();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void register(Class<?> type, AstEmitter<DensityFunction> emitter, String name) {
        try {
            McToAst.REGISTRY.registerExactMatch((Class) type, (AstEmitter) emitter);
            C2MEExtras.LOGGER.info("Density function compiler: added support for {}", name);
        } catch (IllegalArgumentException alreadyRegistered) {
            // C2ME already supports it
        } catch (Throwable t) {
            C2MEExtras.LOGGER.warn("Could not add density function compiler support for {}", name, t);
        }
    }

    /** Rebuilds a function around separately compiled inner functions; falls back to the original on any error. */
    private static DensityFunction rebuild(DensityFunction original, java.util.function.Function<java.util.function.UnaryOperator<DensityFunction>, DensityFunction> rebuilder) {
        try {
            return rebuilder.apply(SeparateCompile::compile);
        } catch (Throwable t) {
            C2MEExtras.LOGGER.warn("Could not rebuild {} with compiled inner functions, running it as is", original.getClass().getName(), t);
            return original;
        }
    }

    private static Class<?> find(String name) {
        try {
            return Class.forName(name, false, ExtraDfcBindings.class.getClassLoader());
        } catch (Throwable t) {
            return null;
        }
    }

    private static Method method(Class<?> owner, String name) throws NoSuchMethodException {
        Method m = owner.getDeclaredMethod(name);
        m.setAccessible(true);
        return m;
    }

    private static void bindEnderscape() {
        // 1.0.x uses net.bunten, the 3.x backport uses net.penumbra; the function is the same.
        bindEnderscape("net.bunten.enderscape.registry.EnderscapeDensityFunctionTypes$DistanceFromCenterGradient");
        bindEnderscape("net.penumbra.enderscape.registry.level.EnderscapeDensityFunctionTypes$DistanceFromCenterGradient");
    }

    private static void bindEnderscape(String className) {
        Class<?> type = find(className);
        if (type == null) return;
        try {
            Method minDistance = method(type, "minDistance");
            Method maxDistance = method(type, "maxDistance");
            Method fromValue = method(type, "fromValue");
            Method toValue = method(type, "toValue");
            register(type, df -> {
                try {
                    return new DistanceGradientNode((int) minDistance.invoke(df), (int) maxDistance.invoke(df),
                            (double) fromValue.invoke(df), (double) toValue.invoke(df));
                } catch (ReflectiveOperationException e) {
                    return new DelegateNode(df);
                }
            }, "Enderscape distance_from_center_gradient (" + type.getName() + ")");
        } catch (Throwable t) {
            C2MEExtras.LOGGER.warn("Enderscape distance_from_center_gradient changed, skipping", t);
        }
    }

    private static void bindEternalStarlight() {
        Class<?> type = find("cn.leolezury.eternalstarlight.common.world.gen.density.SmoothedFunction");
        if (type == null) return;
        try {
            Method input = method(type, "input");
            Method radius = method(type, "radius");
            Method upwardFill = method(type, "upwardFill");
            Constructor<?> ctor = type.getDeclaredConstructor(DensityFunction.class, int.class, double.class);
            ctor.setAccessible(true);
            register(type, df -> new DelegateNode(rebuild(df, compile -> {
                try {
                    // Same arguments Eternal Starlight's own mapAll uses to rebuild it.
                    return (DensityFunction) ctor.newInstance(compile.apply((DensityFunction) input.invoke(df)),
                            (int) radius.invoke(df), (double) upwardFill.invoke(df));
                } catch (ReflectiveOperationException e) {
                    throw new RuntimeException(e);
                }
            })), "Eternal Starlight smoothed");
        } catch (Throwable t) {
            C2MEExtras.LOGGER.warn("Eternal Starlight smoothed function changed, skipping", t);
        }
    }

    /**
     * Eternal Starlight's surface height: caches per 4x4 column on its own (independent
     * of evaluation order), and its seven climate/noise inputs are plain density
     * functions that C2ME can compile. Rebuilt with the same arguments its mapAll uses.
     */
    private static void bindEternalStarlightSurfaceHeight() {
        Class<?> type = find("cn.leolezury.eternalstarlight.common.world.gen.density.SurfaceBiomeHeightFunction");
        if (type == null) return;
        try {
            String[] inner = {"temperature", "humidity", "continentalness", "erosion", "weirdness", "noise", "riverValue"};
            Method[] innerGetters = new Method[inner.length];
            for (int i = 0; i < inner.length; i++) innerGetters[i] = method(type, inner[i]);
            Method biomes = method(type, "biomes");
            Method rivers = method(type, "rivers");
            Method minHeight = method(type, "minHeight");
            Method maxHeight = method(type, "maxHeight");
            Method bankFade = method(type, "bankFade");
            Constructor<?> ctor = null;
            for (Constructor<?> c : type.getDeclaredConstructors()) {
                if (c.getParameterCount() == 12) ctor = c;
            }
            if (ctor == null) throw new NoSuchMethodException("12-argument constructor");
            ctor.setAccessible(true);
            Constructor<?> finalCtor = ctor;
            register(type, df -> new DelegateNode(rebuild(df, compile -> {
                try {
                    Object[] args = new Object[12];
                    args[0] = biomes.invoke(df);
                    for (int i = 0; i < inner.length; i++) args[1 + i] = compile.apply((DensityFunction) innerGetters[i].invoke(df));
                    args[8] = rivers.invoke(df);
                    args[9] = minHeight.invoke(df);
                    args[10] = maxHeight.invoke(df);
                    args[11] = bankFade.invoke(df);
                    return (DensityFunction) finalCtor.newInstance(args);
                } catch (ReflectiveOperationException e) {
                    throw new RuntimeException(e);
                }
            })), "Eternal Starlight surface height");
        } catch (Throwable t) {
            C2MEExtras.LOGGER.warn("Eternal Starlight surface height function changed, skipping", t);
        }
    }

    private static void bindLithostitched() {
        String base = "dev.worldgen.lithostitched.impl.worldgen.densityfunction.CellularDensityFunction";
        Class<?> type = find(base);
        Class<?> conditionType = find(base + "$CellCondition");
        Class<?> gridType = find(base + "$GridDimensions");
        Class<?> returnType = find(base + "$ReturnType");
        if (type == null || conditionType == null || gridType == null || returnType == null) return;
        try {
            Method condition = method(type, "condition");
            Method gridDimensions = method(type, "gridDimensions");
            Method jitter = method(type, "jitter");
            Method returnTypeGetter = method(type, "returnType");
            Method salt = method(type, "salt");
            Method function = method(conditionType, "function");
            Method range = method(conditionType, "range");
            Method fallbackValue = method(conditionType, "fallbackValue");
            Constructor<?> ctor = type.getDeclaredConstructor(Optional.class, gridType, float.class, returnType, int.class);
            Constructor<?> conditionCtor = conditionType.getDeclaredConstructor(DensityFunction.class, net.minecraft.util.InclusiveRange.class, double.class);
            ctor.setAccessible(true);
            conditionCtor.setAccessible(true);
            register(type, df -> {
                try {
                    Optional<?> cond = (Optional<?>) condition.invoke(df);
                    // Without a condition there is nothing inside to compile: the cell noise itself
                    // is plain math that runs the same compiled or not.
                    if (cond.isEmpty()) {
                        if (!CELLULAR_PLAIN_LOGGED.getAndSet(true)) {
                            C2MEExtras.LOGGER.info("Lithostitched cellular without a cell condition found; nothing inside it to compile, so it runs as is");
                        }
                        return new DelegateNode(df);
                    }
                    if (!CELLULAR_COMPILED_LOGGED.getAndSet(true)) {
                        C2MEExtras.LOGGER.info("Lithostitched cellular with a cell condition found; compiling its condition function");
                    }
                    Object c = cond.get();
                    return new DelegateNode(rebuild(df, compile -> {
                        try {
                            Object compiledCondition = conditionCtor.newInstance(
                                    compile.apply((DensityFunction) function.invoke(c)), range.invoke(c), (double) fallbackValue.invoke(c));
                            return (DensityFunction) ctor.newInstance(Optional.of(compiledCondition), gridDimensions.invoke(df),
                                    (float) jitter.invoke(df), returnTypeGetter.invoke(df), (int) salt.invoke(df));
                        } catch (ReflectiveOperationException e) {
                            throw new RuntimeException(e);
                        }
                    }));
                } catch (ReflectiveOperationException e) {
                    return new DelegateNode(df);
                }
            }, "Lithostitched cellular");
        } catch (Throwable t) {
            C2MEExtras.LOGGER.warn("Lithostitched cellular function changed, skipping", t);
        }
    }
}

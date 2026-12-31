package dev.avectus.c2meextras.client;

import dev.avectus.c2meextras.C2MEConfigFile;
import dev.avectus.c2meextras.C2MEExtras;
import net.caffeinemc.mods.sodium.api.config.ConfigEntryPoint;
import net.caffeinemc.mods.sodium.api.config.StorageEventHandler;
import net.caffeinemc.mods.sodium.api.config.option.OptionFlag;
import net.caffeinemc.mods.sodium.api.config.option.OptionImpact;
import net.caffeinemc.mods.sodium.api.config.structure.BooleanOptionBuilder;
import net.caffeinemc.mods.sodium.api.config.structure.ConfigBuilder;
import net.caffeinemc.mods.sodium.api.config.structure.EnumOptionBuilder;
import net.caffeinemc.mods.sodium.api.config.structure.IntegerOptionBuilder;
import net.caffeinemc.mods.sodium.api.config.structure.ModOptionsBuilder;
import net.caffeinemc.mods.sodium.api.config.structure.OptionGroupBuilder;
import net.caffeinemc.mods.sodium.api.config.structure.OptionPageBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.fml.ModList;

/**
 * Adds a "C2ME" entry to Sodium's video settings (Sodium 0.8 config API),
 * the NeoForge 1.21.1 equivalent of FastChunkGen's Embeddium options page.
 */
public final class C2MESodiumOptions implements ConfigEntryPoint {
    private static final String CHUNK_SYSTEM = "com.ishland.c2me.rewrites.chunksystem.common.Config";
    private static final String NOTICKVD = "com.ishland.c2me.notickvd.common.Config";
    private static final String UNCAPVD = "com.ishland.c2me.client.uncapvd.common.Config";
    private static final String DFC = "com.ishland.c2me.opts.dfc.common.Config";
    private static final String WORLDGEN_VANILLA = "com.ishland.c2me.opts.worldgen.vanilla.common.Config";
    private static final String WORLDGEN_FIXES = "com.ishland.c2me.fixes.worldgen.threading_issues.common.Config";
    private static final String SCHEDULING = "com.ishland.c2me.opts.scheduling.common.Config";
    private static final String GLOBAL_EXECUTORS = "com.ishland.c2me.base.common.GlobalExecutors";
    private static final String OPENCL = "com.ishland.c2me.opts.accel.opencl.common.Config";

    private static final StorageEventHandler SAVE = C2MEConfigFile::flush;

    /** Brighter version of the green in C2ME's logo, readable on Sodium's dark background. */
    private static final int C2ME_GREEN = 0x6BB33A;

    public enum AutoSaveMode {
        VANILLA, ENHANCED, PERIODIC
    }

    @Override
    public void registerConfigLate(ConfigBuilder builder) {
        try {
            build(builder);
        } catch (Throwable t) {
            C2MEExtras.LOGGER.error("Could not register the C2ME page in Sodium's settings", t);
        }
    }

    private void build(ConfigBuilder b) {
        String c2meVersion = ModList.get().getModContainerById("c2me")
                .map(c -> c.getModInfo().getVersion().toString())
                .orElse("?");

        ModOptionsBuilder mod = b.registerOwnModOptions()
                .setName("C2ME")
                .setVersion(c2meVersion)
                // the green of C2ME's logo (the blurred forest behind "C2M engine")
                .setColorTheme(b.createColorTheme().setBaseThemeRGB(C2ME_GREEN))
                .setNonTintedIcon(ResourceLocation.fromNamespaceAndPath("c2me", "icon.png"));

        // ---- Page 1: chunk system ----
        OptionPageBuilder general = b.createOptionPage().setName(t("page.general"));

        int cores = Runtime.getRuntime().availableProcessors();
        int maxThreads = Math.max(cores, (int) C2MEConfigFile.getLong("globalExecutorParallelism", GLOBAL_EXECUTORS, "GLOBAL_EXECUTOR_PARALLELISM", cores));
        general.addOptionGroup(b.createOptionGroup()
                .setName(t("group.threads"))
                .addOption(intOption(b, "global_executor_parallelism", "globalExecutorParallelism", GLOBAL_EXECUTORS, "GLOBAL_EXECUTOR_PARALLELISM",
                        cores, 1, maxThreads, 1, OptionImpact.HIGH, v -> Component.translatable("c2me_extras.value.threads", v)))
                .addOption(enumOption(b)));

        general.addOptionGroup(b.createOptionGroup()
                .setName(t("group.chunk_system"))
                .addOption(boolOption(b, "async_serialization", "chunkSystem.asyncSerialization", CHUNK_SYSTEM, "asyncSerialization", true, OptionImpact.MEDIUM))
                .addOption(boolOption(b, "low_memory_mode", "chunkSystem.lowMemoryMode", CHUNK_SYSTEM, "lowMemoryMode", false, OptionImpact.MEDIUM))
                .addOption(boolOption(b, "allow_poi_unloading", "chunkSystem.allowPOIUnloading", CHUNK_SYSTEM, "allowPOIUnloading", true, OptionImpact.LOW))
                .addOption(boolOption(b, "recover_from_errors", "chunkSystem.recoverFromErrors", CHUNK_SYSTEM, "recoverFromErrors", false, OptionImpact.LOW))
                .addOption(boolOption(b, "sync_player_tickets", "chunkSystem.syncPlayerTickets", CHUNK_SYSTEM, "syncPlayerTickets", true, OptionImpact.LOW))
                .addOption(boolOption(b, "fluid_post_processing_to_scheduled_tick", "chunkSystem.fluidPostProcessingToScheduledTick", CHUNK_SYSTEM, "fluidPostProcessingToScheduledTick", false, OptionImpact.MEDIUM))
                .addOption(boolOption(b, "filter_fluid_post_processing", "chunkSystem.filterFluidPostProcessing", CHUNK_SYSTEM, "filterFluidPostProcessing", true, OptionImpact.MEDIUM)));

        // ---- Page 2: world generation ----
        OptionPageBuilder worldgen = b.createOptionPage().setName(t("page.worldgen"));
        worldgen.addOptionGroup(b.createOptionGroup()
                .setName(t("group.worldgen"))
                .addOption(boolOption(b, "density_function_compiler", "vanillaWorldGenOptimizations.useDensityFunctionCompiler", null, null, true, OptionImpact.HIGH))
                .addOption(boolOption(b, "dfc_integrations", "vanillaWorldGenOptimizations.enableBuiltinDFCIntegrations", DFC, "enableBuiltinIntegrations", true, OptionImpact.MEDIUM))
                .addOption(boolOption(b, "native_acceleration", "vanillaWorldGenOptimizations.nativeAcceleration.enabled", null, null, true, OptionImpact.MEDIUM))
                .addOption(boolOption(b, "optimize_aquifer", "vanillaWorldGenOptimizations.optimizeAquifer", WORLDGEN_VANILLA, "optimizeAquifer", true, OptionImpact.MEDIUM))
                .addOption(boolOption(b, "optimize_structure_weight_sampler", "vanillaWorldGenOptimizations.optimizeStructureWeightSampler", WORLDGEN_VANILLA, "optimizeStructureWeightSampler", true, OptionImpact.MEDIUM))
                .addOption(boolOption(b, "end_biome_cache", "vanillaWorldGenOptimizations.useEndBiomeCache", WORLDGEN_VANILLA, "useEndBiomeCache", true, OptionImpact.LOW)));
        worldgen.addOptionGroup(b.createOptionGroup()
                .setName(t("group.fixes"))
                .addOption(boolOption(b, "safe_world_random", "fixes.enforceSafeWorldRandomAccess", WORLDGEN_FIXES, "enforceSafeWorldRandomAccess", true, OptionImpact.LOW))
                .addOption(boolOption(b, "suppress_ghost_mushrooms", "chunkSystem.suppressGhostMushrooms", CHUNK_SYSTEM, "suppressGhostMushrooms", true, OptionImpact.LOW)));

        // ---- Page 3: render distance ----
        OptionPageBuilder distance = b.createOptionPage().setName(t("page.distance"));
        OptionGroupBuilder vd = b.createOptionGroup()
                .setName(t("group.distance"))
                .addOption(boolOption(b, "uncap_view_distance", "clientSideConfig.modifyMaxVDConfig.enabled", null, null, true, OptionImpact.LOW))
                .addOption(intOption(b, "max_view_distance", "clientSideConfig.modifyMaxVDConfig.maxViewDistance", UNCAPVD, "maxViewDistance",
                        248, 32, 248, 4, OptionImpact.HIGH, v -> Component.translatable("c2me_extras.value.chunks", v)))
                .addOption(intOption(b, "max_concurrent_chunk_loads", "noTickViewDistance.maxConcurrentChunkLoads", NOTICKVD, "maxConcurrentChunkLoads",
                        30, 1, 256, 1, OptionImpact.MEDIUM, v -> Component.literal(Integer.toString(v))))
                .addOption(intOption(b, "chunk_sending_speed", "noTickViewDistance.chunkSendingSpeedMultiplierPercentage", NOTICKVD, "chunkSendingSpeedMultiplierPercentage",
                        200, 0, 1000, 25, OptionImpact.MEDIUM, v -> v == 0 ? t("value.unlimited") : Component.literal(v + "%")))
                .addOption(boolOption(b, "ensure_chunk_correctness", "noTickViewDistance.ensureChunkCorrectness", NOTICKVD, "ensureChunkCorrectness", false, OptionImpact.LOW))
                .addOption(extProtocolOption(b));
        distance.addOptionGroup(vd);

        mod.addPage(general).addPage(worldgen).addPage(distance);

        // ---- Page 4: OpenCL (only with C2ME's OpenCL module) ----
        if (ModList.get().isLoaded("c2me_opts_accel_opencl")) {
            OptionPageBuilder opencl = b.createOptionPage().setName(t("page.opencl"));
            opencl.addOptionGroup(b.createOptionGroup()
                    .setName(t("group.opencl"))
                    .addOption(boolOption(b, "opencl_enabled", "openclAccel.enabled", OPENCL, "enabled", true, OptionImpact.HIGH))
                    .addOption(boolOption(b, "opencl_fallback", "openclAccel.allowIncompatibilityFallback", OPENCL, "allowIncompatibilityFallback", false, OptionImpact.LOW))
                    .addOption(boolOption(b, "opencl_biomes", "openclAccel.enableBiomesAcceleration", OPENCL, "enableBiomesAcceleration", true, OptionImpact.MEDIUM))
                    .addOption(boolOption(b, "opencl_low_priority", "openclAccel.lowPriorityQueues", OPENCL, "lowPriorityQueues", true, OptionImpact.LOW)));
            opencl.addOptionGroup(b.createOptionGroup()
                    .setName(t("group.opencl_devices"))
                    .addOption(boolOption(b, "opencl_gpu", "openclAccel.allowGPUDevices", OPENCL, "allowGPUDevices", true, OptionImpact.MEDIUM))
                    .addOption(boolOption(b, "opencl_cpu", "openclAccel.allowCPUDevices", OPENCL, "allowCPUDevices", false, OptionImpact.MEDIUM))
                    .addOption(boolOption(b, "opencl_accelerator", "openclAccel.allowAcceleratorDevices", OPENCL, "allowAcceleratorDevices", true, OptionImpact.LOW)));
            mod.addPage(opencl);
        }
    }

    // ---- builders ----

    private static BooleanOptionBuilder boolOption(ConfigBuilder b, String id, String key, String rtClass, String rtField,
                                                   boolean fallback, OptionImpact impact) {
        boolean current = C2MEConfigFile.getBoolean(key, rtClass, rtField, fallback);
        String forced = C2MEConfigFile.forcedReason(key);

        BooleanOptionBuilder opt = b.createBooleanOption(id(id))
                .setName(name(id, forced))
                .setTooltip(tooltip(id, key, forced))
                .setImpact(impact)
                .setFlags(OptionFlag.REQUIRES_GAME_RESTART)
                .setStorageHandler(SAVE)
                .setDefaultValue(current)
                .setBinding(v -> C2MEConfigFile.set(key, v), () -> C2MEConfigFile.getBoolean(key, rtClass, rtField, fallback));
        if (forced != null) {
            opt.setEnabled(false);
        }
        return opt;
    }

    private static IntegerOptionBuilder intOption(ConfigBuilder b, String id, String key, String rtClass, String rtField,
                                                  int fallback, int min, int max, int step, OptionImpact impact,
                                                  java.util.function.IntFunction<Component> formatter) {
        String forced = C2MEConfigFile.forcedReason(key);
        IntegerOptionBuilder opt = b.createIntegerOption(id(id))
                .setName(name(id, forced))
                .setTooltip(tooltip(id, key, forced))
                .setImpact(impact)
                .setFlags(OptionFlag.REQUIRES_GAME_RESTART)
                .setStorageHandler(SAVE)
                .setRange(min, max, step)
                .setDefaultValue(snap(C2MEConfigFile.getLong(key, rtClass, rtField, fallback), min, max, step))
                .setValueFormatter(formatter::apply)
                .setBinding(v -> C2MEConfigFile.set(key, (long) v),
                        () -> snap(C2MEConfigFile.getLong(key, rtClass, rtField, fallback), min, max, step));
        if (forced != null) {
            opt.setEnabled(false);
        }
        return opt;
    }

    /**
     * C2ME-neoforge#6: some setups fail to join worlds ("end size" / connection errors)
     * until enableExtRenderDistanceProtocol is turned off. The same option exists in
     * two modules, so this toggle writes both keys.
     */
    private static BooleanOptionBuilder extProtocolOption(ConfigBuilder b) {
        String clientKey = "clientSideConfig.modifyMaxVDConfig.enableExtRenderDistanceProtocol";
        String serverKey = "noTickViewDistance.enableExtRenderDistanceProtocol";
        java.util.function.BooleanSupplier current = () ->
                C2MEConfigFile.getBoolean(clientKey, UNCAPVD, "enableExtRenderDistanceProtocol", true)
                        && C2MEConfigFile.getBoolean(serverKey, NOTICKVD, "enableExtRenderDistanceProtocol", true);
        return b.createBooleanOption(id("ext_render_distance_protocol"))
                .setName(t("option.ext_render_distance_protocol"))
                .setTooltip(tooltip("ext_render_distance_protocol", clientKey + ", " + serverKey, null))
                .setImpact(OptionImpact.LOW)
                .setFlags(OptionFlag.REQUIRES_GAME_RESTART)
                .setStorageHandler(SAVE)
                .setDefaultValue(current.getAsBoolean())
                .setBinding(v -> {
                    C2MEConfigFile.set(clientKey, v);
                    C2MEConfigFile.set(serverKey, v);
                }, current::getAsBoolean);
    }

    private static EnumOptionBuilder<AutoSaveMode> enumOption(ConfigBuilder b) {
        String key = "generalOptimizations.autoSave.mode";
        return b.createEnumOption(id("auto_save_mode"), AutoSaveMode.class)
                .setName(t("option.auto_save_mode"))
                .setTooltip(tooltip("auto_save_mode", key, null))
                .setImpact(OptionImpact.MEDIUM)
                .setFlags(OptionFlag.REQUIRES_GAME_RESTART)
                .setStorageHandler(SAVE)
                .setDefaultValue(autoSave(key))
                .setElementNameProvider(m -> t("value.autosave." + m.name().toLowerCase()))
                .setBinding(v -> C2MEConfigFile.set(key, v.name()), () -> autoSave(key));
    }

    private static AutoSaveMode autoSave(String key) {
        String name = C2MEConfigFile.getEnumName(key, SCHEDULING, "autoSaveMode", "ENHANCED");
        try {
            return AutoSaveMode.valueOf(name.replace("\"", "").trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return AutoSaveMode.ENHANCED;
        }
    }

    // ---- helpers ----

    private static int snap(long value, int min, int max, int step) {
        int v = (int) Mth.clamp(value, min, max);
        if (step > 1) {
            v = min + Math.round((v - min) / (float) step) * step;
            v = Mth.clamp(v, min, max);
        }
        return v;
    }

    private static Component tooltip(String id, String key, String forcedReason) {
        MutableComponent c = Component.translatable("c2me_extras.option." + id + ".tooltip");
        if (forcedReason != null) {
            c.append("\n\n").append(Component.translatable("c2me_extras.tooltip.forced", forcedReason));
        }
        c.append("\n\n").append(Component.translatable("c2me_extras.tooltip.key", key));
        return c;
    }

    /** Option name, with a visible "(forced)" mark when C2ME locked it because of another mod. */
    private static Component name(String id, String forcedReason) {
        MutableComponent n = t("option." + id);
        if (forcedReason != null) {
            n.append(" ").append(t("tooltip.forced_mark").withStyle(net.minecraft.ChatFormatting.GOLD));
        }
        return n;
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(C2MEExtras.MOD_ID, path);
    }

    private static MutableComponent t(String key) {
        return Component.translatable("c2me_extras." + key);
    }
}

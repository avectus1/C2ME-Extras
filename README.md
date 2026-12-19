# C2ME-Extras
Unofficial addon for C2ME Neoforge, it adds bug fixes (mostly from FastChunkGen), qol tweaks and much more

## building

put these jars in `libs/` (they are not included here):
- the sodium mod jar from `sodium-neoforge-0.8.15+mc1.21.1.jar` (`META-INF/jarjar/...-mod.jar`)
- `c2me-neoforge-opts-dfc-*.jar` from inside the c2me jar (`META-INF/jars/`)

then run `gradlew build`. the jar ends up in `build/libs/`.

## credits

- c2me by relativitymc / ishland (mit)
- fastchunkgen by misanthropy
- fix for c2me-neoforge#98 based on rhinejtg's patch (mit)

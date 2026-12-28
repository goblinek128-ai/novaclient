# NovaMarket — extracted AutoMarket source

This archive contains the original AutoMarket implementation extracted from the supplied
`BK-Client-3.1.7-decompiled-yarn-src.zip` source archive. It is not a rewritten mock-up.

## Included
- AutoMarket module and history manager
- AutoMarket controller/scanner and related automarket helpers
- Original AutoMarket screen, content views, HUD and GUI controls
- AutoMarket config manager and packet mixin

## Important build note
The supplied archive is a decompiled source tree, not a complete Gradle project. The
selected AutoMarket classes depend on BK Client framework classes, settings, rendering,
localization, mixins and other shared infrastructure. Those dependencies are intentionally
not copied here because the request was to isolate AutoMarket rather than bundle the entire
client. Therefore this extraction is a source-port starting point and is **not standalone
or guaranteed to compile as a Fabric mod**.

The original package names are retained so the extracted code remains traceable to its
source and dependencies. Only visible `BK Client` / `BK-Client` branding text was changed
to `NovaMarket`; Java identifiers and package references were not renamed because doing
so without migrating the complete dependency graph would break the source.

To produce a working standalone JAR, the missing framework dependencies must be ported or
replaced and the entrypoint/mixin wiring must be adapted to the target Minecraft/Fabric version.

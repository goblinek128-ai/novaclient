# NovaMarket — AutoMarket source port

Repository layout for the AutoMarket source files extracted from the supplied decompiled Yarn source archive.

## Included

- Original AutoMarket-related Java source files, kept in their original `dev.bkclient...` package paths.
- Gradle/Fabric project metadata targeting Minecraft 1.21.4 and Java 21.
- GitHub Actions workflow that checks the expected source files and publishes a source ZIP artifact.

## Important build status

This repository is prepared for GitHub upload, but it is **not yet a standalone buildable Fabric mod**. The extracted classes refer to BK Client framework types (module/settings systems, GUI/rendering utilities, managers, mixins and other internal APIs) that are not included in this AutoMarket-only source set. Adding Gradle files cannot replace those missing dependencies, so a JAR build is not claimed and the workflow intentionally packages the source instead of running `gradle build`.

To produce a standalone JAR, the missing dependencies must be identified and ported or replaced with compatible Fabric implementations. The AutoMarket source files themselves have not been rewritten into a new implementation.

# NovaMarket

Standalone Fabric client mod project, based on the AutoMarket feature concepts found in the supplied BK Client source.

## Target
- Minecraft 1.21.4
- Java 21
- Fabric Loader 0.16.14+
- Fabric API

## Build locally
Install Java 21 and Gradle 8.12, then run:

```bash
gradle --no-daemon clean build
```

The compiled mod JAR is placed in `build/libs/`.

## Build on GitHub
1. Upload the contents of this folder to a GitHub repository (keep `.github/workflows/build.yml`).
2. Push to the `main` or `master` branch, or open **Actions** and run **Build NovaMarket** manually.
3. Open the completed workflow run.
4. Download the **NovaMarket-...** artifact from the Artifacts section. Extract the ZIP to get the `.jar` file.

## Controls and settings
- Press Right Shift to open NovaMarket.
- Add an item-name substring and a maximum price.
- AutoMarket scans an open handled container for matching offers.
- Auto-buy is a separate opt-in toggle and is OFF by default.
- Settings are stored in `.minecraft/config/novamarket.json`.

This is a clean standalone implementation, not a byte-for-byte extraction of BK Client. Advanced server-specific handlers, webhook integrations, profiles, and the original UI are not included.

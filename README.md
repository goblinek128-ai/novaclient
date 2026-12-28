# NovaMarket

Standalone Fabric client mod containing only the AutoMarket feature. The screen uses a compact two-panel layout based on the AutoMarket screen structure in the supplied source: a market/rules panel on the left and module settings on the right. All visible client branding is **NovaMarket**; no BK Client branding or other client modules are included.

## Target
- Minecraft 1.21.4
- Java 21
- Fabric Loader 0.16.14+
- Fabric API

## Build
Push the contents of this folder to a GitHub repository. GitHub Actions runs `clean build` and uploads the compiled JAR as an artifact. Download it from **Actions → Build NovaMarket → Artifacts**.

## Controls
- Right Shift: open NovaMarket
- Add an item name and maximum price to create a rule
- Search configured rules
- Click the × at the right of a rule to remove it
- AutoMarket and AutoBuy have separate toggles; AutoBuy starts disabled
- Settings are stored in `.minecraft/config/novamarket.json`

This is a standalone implementation with a recreated screen layout, not a byte-for-byte copy of the original client's proprietary UI framework or all of its server-specific handlers. Build has not yet been verified locally because Gradle is unavailable in the current environment.

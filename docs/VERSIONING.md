# DiplomateCraft versioning

The mod version is maintained in one place: `mod_version` in `gradle.properties`. The built JAR name and Forge metadata use this value, and the in-game Mods list displays `DiplomateCraft <version>` automatically.

Use three numeric components: `major.minor.patch`.

- **Small fixes or a limited adjustment:** increment the last component. Example: `1.1.1` → `1.1.2`.
- **A substantial feature update:** increment the middle component and keep the last component, matching the project's requested convention. Example: `1.1.1` → `1.2.1`.
- **A breaking save format, major redesign, or incompatible release:** increment the first component. Example: `1.2.1` → `2.2.1`.

Version impact is a release decision, not something Gradle can infer reliably from the amount of changed code. Before a release, update `mod_version` once; Gradle then propagates it to the JAR, Forge metadata, and displayed mod name.

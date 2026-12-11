# Scratch Favorites

A JetBrains IDE plugin that keeps a **global** list of favorite scratch files, shared across all your projects.

Bookmarks are per project; scratch files are not. Scratch Favorites keeps the scratches you use most one click away, whichever project you have open.

## Features

- **Mark a favorite:** right-click a scratch file (in *Scratches and Consoles* or on its editor tab) → **Add to Scratch Favorites**. The same action removes it.
- **Open:** the **Scratch Favorites** tool window lists your favorites; a single click (or Enter) opens the file.
- **Organize:** reorder or remove favorites from the toolbar, the context menu, or with the Delete key.
- **Stays in sync:** renamed or moved scratches stay in the list; deleted ones are removed automatically.
- **Global:** the list is stored at the application level (`options/scratchFavorites.xml`), so every project sees the same favorites.

> In the new UI, the tool window may first appear under the **⋯** (More tool windows) menu of the left toolbar. Drag it onto the toolbar to keep it visible.

## Compatibility

Any JetBrains IDE based on the IntelliJ Platform 2026.3 (build 263) or newer.

## Building

Requires JDK 25 (Gradle can provision it automatically).

```bash
./gradlew buildPlugin
```

The plugin ZIP is written to `build/distributions/`. Install it with *Settings → Plugins → ⚙ → Install Plugin from Disk…*

By default the build downloads PhpStorm `platformVersion` (see `gradle.properties`). To build against a local IDE instead, set `platformPath` in `~/.gradle/gradle.properties` or pass it on the command line:

```bash
./gradlew buildPlugin -PplatformPath="/path/to/your/IDE"
```

To try the plugin in a sandboxed IDE instance: `./gradlew runIde`.

## License

[MIT](LICENSE)

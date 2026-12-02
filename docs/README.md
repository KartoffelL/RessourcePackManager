# RPM Datapack Studio v0.4.0

A static, browser-based RPM datapack project editor. Designed for GitHub Pages; no backend or account is required.

## Run locally

Serve this folder with a static HTTP server (recommended) or publish it to GitHub Pages. The app loads `minecraft_items.txt` and JSZip from the web, so a `file://` launch may not provide every feature.

## Deploy to GitHub Pages

1. Create a GitHub repository.
2. Upload the contents of this folder to the repository root.
3. In repository Settings → Pages, select the deployment branch and `/ (root)`.
4. Wait for GitHub Pages to publish the site.

## v0.4.0 changes

- Custom items are displayed in a collapsible hierarchy grouped by base material and nested subfolders. The hierarchy mirrors the generated ZIP paths.
- Items can be dragged onto another folder or base-material directory to move them; the item path is updated in the project.
- Added item search across identifier, namespace-qualified identifier, base material and folder path.
- Item PNG icons are shown in the tree. Known local-project and dependency icons are also shown beside recipe ingredients and in shaped crafting slots.
- Added autocomplete for recipe results, ingredient identifiers and base materials. Suggestions come from this project's custom items, linked dependency projects and `minecraft_items.txt`.
- `minecraft_items.txt` is a plain-text, one-identifier-per-line list. Edit it to match the Minecraft version and item catalogue you target.
- Added a project library: create multiple projects, switch between them, and import existing datapack ZIPs as separate projects without overwriting the active project.
- Added project dependencies by linking another project in the local project library. Dependency items and their available icons are used for suggestions and previews. Dependencies are not copied into the generated datapack ZIP.
- Project backups include linked dependency project data and binary icons. Importing a backup creates a separate project.
- Expanded ingredient labels to identify roles such as bottle item, brewing ingredient, trade article, smithing template, base item, addition and cooking input.
- Replaced shaped-grid empty labels with `_` and made the recipe editor more horizontal on wide screens.
- Added contextual tooltips to common item, recipe, ingredient and trade fields; kept the editor more compact.

## Datapack import scope

The importer reads `pack.mcmeta` and supported RPM files under `data/<namespace>/rpm/`:

- `armor/*.png`
- `sounds/*.json` and matching `sounds/*.ogg`
- `items/<base_material>/<subfolders>/<identifier>.item`, `.json` and `.png`
- Java model files at `assets/<namespace>/models/item/<identifier>.json`

A ZIP without an RPM resource directory can still be imported for its `pack.mcmeta`; its namespace starts as `example_pack` and should be set in project settings. This is not a general-purpose importer for arbitrary Minecraft datapack functions, tags, loot tables, recipes or advancements; unsupported files are not retained in the generated project.

## Project dependencies

Dependencies are references to other projects stored in the same browser profile. They provide custom item identifiers and icon previews for recipe editing. They are not merged into the active project's ZIP. Export the active project's `.rpm-project.json` backup to include its linked dependencies when moving it to another browser.

## Compatibility notes

- Pack format is manually supplied.
- The app does not verify RPM/Minecraft runtime compatibility.
- ZIP import/export uses JSZip from a CDN and therefore requires an internet connection unless the dependency is bundled locally.
- `minecraft_items.txt` is a starter list, not an authoritative versioned Minecraft registry. Keep it aligned with your target game version.
- Vanilla icon textures are not bundled; only custom item PNGs imported into the project/dependencies are previewed.

## Helpful references

- [MCStacker](https://mcstacker.net/) — item component command and SNBT assistance.
- [Minecraft Wiki: Items](https://minecraft.wiki/w/Item) — vanilla item reference.
- [GitHub Pages documentation](https://docs.github.com/en/pages) — hosting the static application.

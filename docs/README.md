# RPM Datapack Studio v0.4.2

A static, browser-based editor for RPM datapack resources. It runs on GitHub Pages or any static web host; no application server or account is required.

## Run and deploy

1. Serve this folder over HTTP, or publish it with [GitHub Pages](https://docs.github.com/en/pages).
2. Open `index.html` from the hosted site.
3. Keep `minecraft_items.txt` beside `index.html`; it supplies the vanilla item-ID autocomplete list.

The app stores project metadata in browser storage and uploaded files in IndexedDB. Use **Export project** to create a portable project backup. Use **Generate ZIP** to build the datapack archive.

## Supported resources

- **Armor textures:** PNG files exported to `data/<namespace>/rpm/armor/`.
- **Sounds:** OGG files and category JSON companions exported to `data/<namespace>/rpm/sounds/`.
- **Custom items:** `.item`, `.json` and PNG files exported below `data/<namespace>/rpm/items/<base_material>/`; optional Java model JSON files are exported below `assets/<namespace>/models/item/`.

Custom items are grouped by their export folders. Drag an item onto another folder to move it. Identifiers must be unique across the project, regardless of base material or subfolder.

## Recipes and item references

Recipe forms expose properties for the selected recipe type. Ingredient values can be direct item IDs or structured objects; additional object properties are preserved. Ingredient counts and shaped-grid references are validated before saving. Autocomplete combines vanilla IDs from `minecraft_items.txt`, the current project and linked projects.

The item editor also includes a searchable icon catalogue with category filtering. Matching ingredient IDs show a preview from the [Minecraft Item Icons](https://github.com/Webisso/minecraft-item-icons) catalogue. The app loads its static `categories.json` and `icons.json` files from GitHub Pages and displays thumbnail assets. This feature requires an internet connection. If the catalogue is unavailable, recipe editing remains usable and the icon preview falls back to a placeholder.

## Image editing

There is no built-in pixel editor. Use the [Piskel web editor](https://piskelapp.github.io/piskel/) to edit a PNG, export it, then upload the exported file in RPM Datapack Studio.

For item component text, see [MCStacker](https://mcstacker.net/). For general Minecraft references, see the [Minecraft Wiki](https://minecraft.wiki/).

## Project library and dependencies

Projects are stored in the current browser profile. A dependency links another local project so its custom item IDs and uploaded icons can be used in autocomplete and previews. Dependency data is not merged into the active project's datapack ZIP. Project backups include linked dependency data and binary assets.

## Import scope

The ZIP importer reads `pack.mcmeta` and supported RPM files under `data/<namespace>/rpm/`:

- `armor/*.png`
- `sounds/*.json` and matching `sounds/*.ogg`
- `items/<base_material>/<subfolders>/<identifier>.item`, `.json` and `.png`
- Java model files at `assets/<namespace>/models/item/<identifier>.json`

This is not a general-purpose datapack importer. Unsupported functions, tags, loot tables, recipes, advancements and other files are not retained when the project is regenerated.

## External dependencies and attribution

- [JSZip](https://github.com/Stuk/jszip) — ZIP import and export; MIT License. Loaded from cdnjs.
- [Minecraft Item Icons](https://github.com/Webisso/minecraft-item-icons) — icon catalogue and image assets; the repository is MIT-licensed, and upstream asset notices may also apply.
- [Piskel](https://piskelapp.github.io/piskel/) — external PNG editor; not embedded in this application.
- [MCStacker](https://mcstacker.net/) and [Minecraft Wiki](https://minecraft.wiki/) — reference resources.

RPM Datapack Studio was developed with AI assistance. Review generated files against the RPM and Minecraft versions you target. Minecraft is a trademark of Mojang Studios; this project is not affiliated with or endorsed by Mojang or Microsoft.

## Compatibility notes

- Pack format is entered manually; the app does not infer or verify version compatibility.
- JSZip and the Minecraft icon catalogue are external resources, so ZIP import/export and vanilla icon previews require network access.
- `minecraft_items.txt` is a starter autocomplete list, not an authoritative or automatically versioned Minecraft registry.
- The icon catalogue is best-effort: only exact normalized matches against its item names and filenames are displayed.

## Release notes

### v0.4.2

- Load vanilla item thumbnails from the static Minecraft Item Icons JSON catalogue, with searchable catalogue browsing and category filtering. Custom project/dependency PNGs take precedence over catalogue thumbnails.
- Fetch the category index and use its labels in icon hover text.
- Link directly to the Piskel web editor beside PNG upload controls and in About; no built-in editor or iframe integration is included.
- Add the missing About button that the existing JavaScript expected, preventing a startup error.
- Improve wording in resource descriptions, editor hints and project guidance.

### v0.4.1

- Enforce globally unique custom item identifiers.
- Prevent ingredient deletion when it would leave shaped or shapeless recipes empty.
- Add AI attribution and links to external tools and references.
- Improve keyboard focus visibility and dialog scrolling.

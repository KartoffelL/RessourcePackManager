# RPM Datapack Studio v0.3.0

A static, browser-based RPM datapack project editor. Designed for GitHub Pages; no backend or account is required.

## Run locally
Open `index.html` in a modern browser, or serve this folder with any static HTTP server.

## Deploy to GitHub Pages
1. Create a GitHub repository.
2. Upload the contents of this folder to the repository root.
3. In repository Settings → Pages, select the deployment branch and `/ (root)`.
4. Wait for GitHub Pages to publish the site.

## v0.3.0 changes
- Removed the broken archive/file preview navigation and screen.
- Closing the resource editor through the backdrop, close icon, or Cancel now asks for confirmation before discarding unsaved edits.
- Added PNG previews in armor texture and custom item editors, including previews of previously saved uploads.
- Added OGG playback controls in the sound editor for newly selected and previously saved sound files.
- Recipe ingredient counts are fixed for recipe types with an exact count; their add/remove controls are hidden.
- Shapeless recipes retain a flexible ingredient list with a minimum of one ingredient.
- Shaped recipes use a 3×3 grid with letter-coded, color-coded ingredient slots. The generated `shape` string is cropped to the smallest rectangular occupied area, preserving 2×2, 1×1, 2×1 and other smaller recipes.
- Added a Java trim-pattern selector and corrected merchant `experienceReward` to a boolean.
- Cooking defaults: 15 experience and 100 ticks for furnace/smoking/blasting; 15 experience and 400 ticks for campfire.
- Added integer validation for cooking experience/time and merchant integer properties.

## Supported recipe types
`shaped`, `shapeless`, `smoking`, `furnace`, `blasting`, `brewing`, `stonecutting`, `smithingtrim`, `smithingtransform`, `merchant`, and `campfire`.

## Project storage
Project metadata is stored in LocalStorage; uploaded binaries are stored in IndexedDB. Data stays in the current browser profile. Use **Export project** to create a portable backup regularly.

## Compatibility notes
- The pack format is manually supplied.
- The app does not verify RPM/Minecraft runtime compatibility.
- ZIP export uses JSZip from a CDN and therefore requires an internet connection unless the dependency is bundled locally.
- Java model JSON is written under `assets/`; the custom item definition and icon remain under `data/`.

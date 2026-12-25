# Interface Pack Foundation

ANIRUDH INTERFACE STUDIO will support versioned, switchable visual asset packs. This first foundation defines a strict metadata and archive-entry validation contract only.

## Planned package layout

- `manifest.json`: pack identity, semantic version, minimum app version, display name and scene path.
- `scene/*.glb` or `scene/*.gltf`: visual scene assets.
- `textures/*`: PNG, JPEG, WebP or KTX2 textures.
- Optional glTF buffers and JSON metadata.

## Safety limits

- At most 250 ZIP entries.
- At most 150 MiB per uncompressed file and 500 MiB total.
- Reject absolute paths, parent traversal, control characters, duplicate paths and unsupported extensions.
- Only data assets are allowed. No scripts, HTML, executable code, native libraries or install hooks.
- The validator runs before extraction. A later importer must stream entries, enforce the same byte limits while copying, write into a temporary app-private directory, verify checksums, and atomically activate only after complete validation.

## Current scope

This change does not parse ZIP files, extract assets, render 3D, download packs, or change the app's current UI. It is a tested validation contract that lets us add the importer and renderer without trusting arbitrary ZIP contents. The renderer choice and device-memory budget remain a separate compatibility decision.

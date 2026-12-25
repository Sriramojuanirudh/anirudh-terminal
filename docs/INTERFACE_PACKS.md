# Interface Pack Format and Import Safety

ANIRUDH INTERFACE STUDIO accepts versioned, asset-only ZIP packages. Packages are imported into app-private storage; the app never executes code from a package.

## Required archive layout

The first ZIP entry must be root `manifest.json`. Remaining entries may contain:

- `scene/*.glb` or `scene/*.gltf`
- `textures/*`: PNG, JPEG, WebP or KTX2
- glTF buffer files (`.bin`) and JSON metadata

Example manifest (all packaged assets except manifest.json must have a SHA-256 entry):

```json
{
  "packId": "studio.midnight",
  "version": "1.0.0",
  "minimumAppVersionCode": 2,
  "displayName": "Midnight Studio",
  "sceneFile": "scene/main.glb",
  "assetSha256": {
    "scene/main.glb": "64-character-lowercase-sha256-hex-digest",
    "textures/albedo.webp": "64-character-lowercase-sha256-hex-digest"
  }
}
```

The application must decode this JSON into `InterfacePackManifest`. The manifest decoder must reject missing fields, wrong JSON types, duplicate keys and unknown schema versions.

## Import pipeline

1. Open the ZIP with Android's system document picker.
2. Require `manifest.json` as the first entry and cap it at 64 KiB.
3. Stream every entry to a temporary app-private directory.
4. Reject absolute paths, traversal, duplicate paths, control characters and unsupported extensions.
5. Enforce 250 entries, 150 MiB per file and 500 MiB total actual decompressed bytes.
6. Compute SHA-256 while streaming and compare every asset against the manifest.
7. Validate the scene path and app-version requirement.
8. Atomically move the completed staging directory into the versioned package store.
9. Activate by atomically replacing the active-package pointer; retain the previous pointer for rollback.

## Security limits

- No scripts, HTML, executable code, native libraries, install hooks or downloaded plugins.
- No archive-controlled paths outside the staging directory.
- The importer uses actual streamed byte counts, not ZIP-declared sizes, to limit decompression bombs.
- SHA-256 detects package corruption or mismatch against the manifest. It does not prove who published a package. Publisher signatures and a trusted signing-key policy are a later requirement before sharing packs from untrusted sources.
- The renderer must load only validated local assets and enforce device-specific GPU/memory budgets.

## Current scope

Implemented: validation contract, bounded ZIP streaming importer, checksum comparison, app-private versioned installation, active package selection, previous-version rollback, and unit tests.

Not yet implemented: Android file-picker UI, strict production JSON decoder wiring, GLB/glTF renderer, visual theme mapping, animation controls, package deletion/cleanup UI, publisher signatures, and physical-device performance testing.

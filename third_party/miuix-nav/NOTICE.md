# Miuix navigation for Melody

Vendored from compose-miuix-ui/miuix tag v0.9.5-rc06 under Apache-2.0.
The upstream copyright and SPDX headers are retained in each source file.

Only the Android navigation implementation is built. Android actual functions
are ordinary functions here; the multiplatform declarations are omitted.

Local rendering changes:
- Mask the complete moving container in a single offscreen canvas layer, using
  the same outline and frame as the geometry transform.
- Mask retained source drawings before replay, freeze the retained drawing during
  handoff, and exclude elevation from the retained source layer.
- Fade the fullscreen scrim completely before source handoff to prevent the dim
  layer from entering a returning glass card's backdrop capture.

App route ownership, predictive back, source reconnection and resource lifetime
continue to use the upstream navigation runtime.

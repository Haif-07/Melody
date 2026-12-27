# Classipod CoverFlow

Copyright (c) 2025, Aditya R. All rights reserved.

This product includes software developed by Aditya R.

Source: https://github.com/adeeteya/Classipod

Revision: `c92125d79afec31c9f1cca9e14dab05fd360d823`.

The original source files are preserved under `upstream/` with their original paths:

- `lib/features/music/cover_flow/widgets/cover_flow_carousel.dart`
- `lib/features/music/cover_flow/cover_flow_motion.dart`
- `lib/features/music/cover_flow/screens/cover_flow_screen.dart`
- `lib/features/now_playing/widgets/album_reflective_art.dart`

Classipod is licensed under BSD-4-Clause. The complete original license is included as `LICENSE`. The license and this notice are also distributed in the APK under `assets/licenses/classipod/`.

Melody ports these components from Flutter to Kotlin/Jetpack Compose in `ClassipodCoverFlow.kt`. The port retains the original spacing coefficients (0.25 front spread and 0.085 side spread), distance-based draw order, 0.25 reflection ratio, centered perspective/scale/rotation Matrix4 (0.35 perspective, 0.22 scale reduction and 0.95 radian side rotation), 0.14 page viewport fraction, page snap spring and 400 ms easeOutSine selection animation. The planar projection of the original Matrix4 is rendered as an Android Canvas matrix. The side offset continues beyond the original three-cover window, with the visible range and fade distance calculated from viewport width so available side covers extend to the screen edges.

The same carousel serves the fullscreen landscape view and the portrait library shelf. In landscape, cover size is limited to 31.25% of viewport width and two thirds of viewport height; the front face stays vertically centered while browsing and expanding. The track list remains vertically centered with five whole-pixel rows; its spacing places the first and last text edges at the front face's top and bottom. The current track uses one fixed accent derived from the album dominant hue for its text and equalizer indicator, without a row background. A subtle dark edge of the same hue improves readability across the gradient; the color does not depend on row position, and the indicator animates during playback. Landscape hides metadata below the expanded cover. Portrait retains its existing cover size and metadata labels. The layout width supplied to the original offset formula is derived from the side transform's projected inner edge, with the front face overlapping the nearest side covers by 2% of cover width. Subsequent side covers have an independent spacing increment equal to 2% of cover width, leaving the front overlap unchanged. The source perspective, rotation, side scale and reflection ratio remain unchanged.

The user-provided image guides the background and the requested cover size/spacing refinements. The gradient background is sampled from the actual top and bottom edges of the centered artwork, including white and black pixels, with no forced saturation or replacement hue. The reflection preserves the source light/dark overlay's alpha using an alpha mask to blend with this custom background.

Melody integration uses its saved albums, artwork cache and accessibility actions. Each shelf entry keeps a randomly selected album (or the album passed from the portrait shelf) at the middle index by rotating the display order, preserving the cyclic order of the other albums without changing saved data. Even-sized collections have at most one extra album on either side. Selecting a centered album in landscape opens Melody's track list alongside the cover and fades out its reflection without showing metadata below the cover; selecting a side album centers it first. Both orientations provide a light haptic tick when scrolling across album centers. Portrait opens the centered album's detail page and retains the registered container transition. Cover faces and reflection top corners use 3dp radii in landscape and the existing 12dp radii in portrait.

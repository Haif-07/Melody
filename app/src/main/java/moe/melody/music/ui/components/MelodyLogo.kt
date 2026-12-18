package moe.melody.music.ui.components

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.vectorResource
import moe.melody.music.R

@Composable
fun MelodyLogo(modifier: Modifier = Modifier, colorFilter: ColorFilter? = null) {
    Image(painter = painterResource(R.drawable.melody_logo), contentDescription = null,
        modifier = modifier, colorFilter = colorFilter)
}

/** The supplied M silhouette inside a disk, matching the neighboring navigation symbols. */
@Composable
internal fun rememberMelodyLogoVector(): ImageVector =
    ImageVector.vectorResource(R.drawable.ic_melody_navigation)

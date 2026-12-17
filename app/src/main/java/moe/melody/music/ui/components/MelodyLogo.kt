package moe.melody.music.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import moe.melody.music.R

@Composable
fun MelodyLogo(modifier: Modifier = Modifier) {
    Image(painter = painterResource(R.drawable.melody_logo), contentDescription = null,
        modifier = modifier.clip(RoundedCornerShape(24)))
}

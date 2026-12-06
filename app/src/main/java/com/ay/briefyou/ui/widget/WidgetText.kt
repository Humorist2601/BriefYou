package com.ay.briefyou.ui.widget

import android.annotation.SuppressLint
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.layout.ContentScale
import androidx.glance.layout.size
import androidx.glance.unit.ColorProvider

/** Brief You: shows a picture from [WidgetBitmaps] (text or a chip in Google Sans Flex) at its size. */
@Composable
fun PictureImage(
    picture: WidgetBitmaps.Picture,
    description: String? = null,
    modifier: GlanceModifier = GlanceModifier,
) {
    Image(
        provider = ImageProvider(picture.bitmap),
        contentDescription = description,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(picture.widthDp.dp, picture.heightDp.dp),
    )
}

/** The colour as it is right now (light or dark), for drawing into pictures. */
@SuppressLint("RestrictedApi")
fun ColorProvider.argb(context: Context): Int = getColor(context).toArgb()

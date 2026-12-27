package net.isputnik.tv.photos

import android.content.Context
import android.view.LayoutInflater
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView

/** A PlayerView for a family video, drawn on a TextureView so a portrait clip's
 *  rotation is applied (res/layout/photos_player_view.xml says why). */
internal fun homeVideoView(context: Context): PlayerView =
    (LayoutInflater.from(context).inflate(R.layout.photos_player_view, null) as PlayerView).apply {
        useController = false
        isFocusable = false
        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
    }

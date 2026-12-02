package app.morphe.spotify.homecleaner.patches.shared

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility

object Constants {
    val COMPATIBILITY_SPOTIFY = Compatibility(
        name = "Spotify",
        packageName = "com.spotify.music",
        apkFileType = ApkFileType.APKM,
        appIconColor = 0x1ED760,
        targets = listOf(
            AppTarget(
                version = null,
                isExperimental = false,
            )
        ),
    )
}

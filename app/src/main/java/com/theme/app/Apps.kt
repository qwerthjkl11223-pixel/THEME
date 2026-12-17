package com.theme.app

import android.content.Context
import android.content.Intent

data class AppEntry(val label: String, val pkg: String, val iconRes: Int)

private val iconMap: Map<String, String> = mapOf(
    "com.android.dialer" to "phone",
    "com.google.android.dialer" to "phone",
    "com.android.mms" to "messages",
    "com.google.android.apps.messaging" to "messages",
    "com.android.contacts" to "contacts",
    "com.google.android.contacts" to "contacts",
    "com.android.camera" to "camera",
    "com.android.camera2" to "camera",
    "com.google.android.GoogleCamera" to "camera",
    "com.coloros.gallery3d" to "gallery",
    "com.google.android.apps.photos" to "photos",
    "com.android.chrome" to "chrome",
    "com.google.android.youtube" to "youtube",
    "com.google.android.apps.youtube.music" to "yt_music",
    "com.spotify.music" to "spotify",
    "com.whatsapp" to "whatsapp",
    "com.google.android.apps.maps" to "maps",
    "com.google.android.calendar" to "calendar",
    "com.android.deskclock" to "clock",
    "com.google.android.deskclock" to "clock",
    "com.google.android.keep" to "notes",
    "com.coloros.note" to "notes",
    "com.android.settings" to "settings",
    "com.google.android.apps.nbu.files" to "files",
    "com.android.documentsui" to "files",
    "com.google.android.gm" to "gmail",
    "com.android.vending" to "play_store",
    "com.android.calculator2" to "calculator",
    "com.google.android.calculator" to "calculator",
    "com.android.soundrecorder" to "recorder",
    "com.google.android.apps.docs" to "drive",
    "com.google.android.apps.translate" to "translate",
    "com.google.ar.lens" to "lens",
    "com.duolingo" to "duolingo",
    "com.netflix.mediaclient" to "netflix",
    "com.amazon.avod.thirdpartyclient" to "prime_video",
    "com.disney.disneyplus" to "disney_plus",
    "com.amazon.mShop.android.shopping" to "amazon",
    "com.instagram.android" to "instagram",
    "com.pinterest" to "pinterest",
    "com.reddit.frontpage" to "reddit",
    "com.linkedin.android" to "linkedin",
    "com.discord" to "discord",
    "com.twitter.android" to "x",
    "com.snapchat.android" to "snapchat",
    "org.telegram.messenger" to "telegram",
    "com.google.android.apps.books" to "books",
    "com.google.android.apps.docs.scanner" to "scanner",
    "com.android.music" to "play_music",
    "com.google.android.music" to "play_music",
    "com.coloros.music" to "music"
)

fun iconResFor(ctx: Context, key: String?): Int {
    if (key == null) return 0
    return ctx.resources.getIdentifier("ic_$key", "drawable", ctx.packageName)
}

fun loadApps(ctx: Context): List<AppEntry> {
    val pm = ctx.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(intent, 0)
        .map { ri ->
            val pkg = ri.activityInfo.packageName
            AppEntry(
                label = ri.loadLabel(pm).toString(),
                pkg = pkg,
                iconRes = iconResFor(ctx, iconMap[pkg])
            )
        }
        .filter { it.pkg != ctx.packageName }
        .distinctBy { it.pkg }
        .sortedBy { it.label.lowercase() }
}

fun launchApp(ctx: Context, pkg: String) {
    val intent = ctx.packageManager.getLaunchIntentForPackage(pkg) ?: return
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    ctx.startActivity(intent)
}

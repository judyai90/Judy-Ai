package com.judy.ai.speech

import android.content.Context
import android.content.res.AssetManager
import org.vosk.Model
import java.io.File

/** مدل کوچک فارسی Vosk از assets/model-fa به حافظه داخلی کپی و بارگذاری می‌شود. */
object VoskModel {
    private const val ASSET = "model-fa"
    private const val VERSION = "v1"
    private var model: Model? = null

    fun hasBundledModel(ctx: Context): Boolean =
        try { ctx.assets.list(ASSET)?.isNotEmpty() == true } catch (_: Exception) { false }

    @Synchronized
    fun get(ctx: Context): Model {
        model?.let { return it }
        val dir = File(ctx.filesDir, ASSET)
        val marker = File(dir, ".ok_$VERSION")
        if (!marker.exists()) {
            if (!hasBundledModel(ctx)) throw IllegalStateException("مدل فارسی داخل APK نیست")
            dir.deleteRecursively()
            copyAssets(ctx.assets, ASSET, dir)
            marker.writeText("ok")
        }
        return Model(dir.absolutePath).also { model = it }
    }

    private fun copyAssets(am: AssetManager, path: String, dest: File) {
        val children = am.list(path) ?: emptyArray()
        if (children.isEmpty()) {
            try {
                dest.parentFile?.mkdirs()
                am.open(path).use { i -> dest.outputStream().use { o -> i.copyTo(o) } }
            } catch (_: java.io.IOException) {
                dest.mkdirs()
            }
        } else {
            dest.mkdirs()
            for (c in children) copyAssets(am, "$path/$c", File(dest, c))
        }
    }
}

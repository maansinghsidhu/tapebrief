package io.appfactory.tapebrief.platform.stt

import android.content.Context
import io.appfactory.tapebrief.domain.stt.EngineFamily
import io.appfactory.tapebrief.domain.stt.ModelCatalog
import io.appfactory.tapebrief.domain.stt.SpeechModelSpec
import java.io.File

/** Where downloaded speech models live: `files/models/<id>/` plus a `.complete` marker. */
class ModelStore(context: Context) {
    val root: File = File(context.filesDir, "models").apply { mkdirs() }

    fun dir(spec: SpeechModelSpec): File = File(root, spec.id)

    fun partFile(spec: SpeechModelSpec): File = File(root, "${spec.id}.part")

    private fun marker(spec: SpeechModelSpec): File = File(dir(spec), ".complete")

    fun isInstalled(spec: SpeechModelSpec): Boolean = marker(spec).exists()

    fun markInstalled(spec: SpeechModelSpec) {
        dir(spec).mkdirs()
        marker(spec).writeText(System.currentTimeMillis().toString())
    }

    fun installed(): List<SpeechModelSpec> = ModelCatalog.models.filter(::isInstalled)

    fun partialBytes(spec: SpeechModelSpec): Long = partFile(spec).takeIf { it.exists() }?.length() ?: 0L

    /** Vosk archives unpack into a nested folder; find the directory holding `am/` or `conf/`. */
    fun modelPath(spec: SpeechModelSpec): File? {
        val base = dir(spec)
        if (!isInstalled(spec)) return null
        return when (spec.family) {
            EngineFamily.VOSK ->
                base
                    .walkTopDown()
                    .maxDepth(3)
                    .firstOrNull { it.isDirectory && (File(it, "am").exists() || File(it, "conf").exists()) }
            EngineFamily.WHISPER -> base.listFiles { f -> f.name.endsWith(".bin") }?.firstOrNull()
            EngineFamily.DEMO -> null
        }
    }

    fun delete(spec: SpeechModelSpec) {
        dir(spec).deleteRecursively()
        partFile(spec).delete()
    }

    fun usedBytes(): Long = root.walkTopDown().filter { it.isFile }.sumOf { it.length() }
}

package com.skohscripts.kairos.web

import com.skohscripts.kairos.core.notes.AudioBudget
import com.skohscripts.kairos.core.notes.EncodedAudio
import com.skohscripts.kairos.core.notes.OggOpus
import com.skohscripts.kairos.ui.notes.VoicePlayer
import com.skohscripts.kairos.ui.notes.VoiceRecording
import com.skohscripts.kairos.ui.notes.VoiceService
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.await
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.io.encoding.Base64
import kotlin.random.Random

/**
 * Notes vocales dans le navigateur (docs/spec/notes-vocales.md § Web) : `kairos-web.js` capture le micro et encode l'Opus
 * (WebCodecs) ; Kotlin interroge l'état toutes les 100 ms et enveloppe les paquets dans l'Ogg ([OggOpus], code commun). Lecture
 * par un élément `<audio>`. Un navigateur sans `AudioEncoder` ni `AudioWorklet` n'a pas de bouton.
 */
@OptIn(ExperimentalWasmJsInterop::class)
internal object WebVoice : VoiceService {
    private val scope = MainScope()
    private var nextPlayer = 0

    override val canRecord: Boolean by lazy { runCatching { KairosWeb.voiceSupported() }.getOrDefault(false) }

    override suspend fun record(): VoiceRecording? {
        val answer = runCatching { KairosWeb.voiceStart(AudioBudget.MAX_DURATION_MS.toInt()).await<JsString>().toString() }.getOrNull()
        return if (answer == "ok") WebRecording() else null
    }

    override fun player(data: String, durationMs: Long): VoicePlayer = WebPlayer(nextPlayer++, data, durationMs)

    private class WebRecording : VoiceRecording {
        override val elapsedMs = MutableStateFlow(0L)
        override val level = MutableStateFlow(0f)
        override val ended = MutableStateFlow(false)
        private val poll: Job = scope.launch {
            while (isActive) {
                elapsedMs.value = KairosWeb.voiceElapsedMs().toLong()
                level.value = KairosWeb.voiceLevel().toFloat()
                if (KairosWeb.voiceEnded()) ended.value = true
                delay(100)
            }
        }

        override suspend fun stop(): EncodedAudio? {
            poll.cancel()
            val json = runCatching { KairosWeb.voiceStop().await<JsString>().toString() }.getOrNull()
            if (json.isNullOrEmpty()) return null
            return runCatching {
                val root = Json.parseToJsonElement(json).jsonObject
                val packets = root.getValue("packets").jsonArray.map { Base64.decode(it.jsonPrimitive.content) }.filter { it.isNotEmpty() }
                val samples = root.getValue("samples").jsonPrimitive.int.toLong()
                val preSkip = root.getValue("preSkip").jsonPrimitive.int
                if (packets.isEmpty()) return null
                val ogg = OggOpus.write(packets, preSkip, AudioBudget.SAMPLE_RATE, Random.nextInt(), endSamples = samples)
                EncodedAudio(AudioBudget.OGG_OPUS, samples * 1_000 / AudioBudget.SAMPLE_RATE, Base64.encode(ogg))
            }.getOrNull()
        }

        override fun cancel() {
            poll.cancel()
            runCatching { KairosWeb.voiceCancel() }
        }
    }

    private class WebPlayer(private val id: Int, private val data: String, override val durationMs: Long) : VoicePlayer {
        override val positionMs = MutableStateFlow(0L)
        override val playing = MutableStateFlow(false)
        private var poll: Job? = null

        override fun play() {
            KairosWeb.voicePlay(id, data)
            playing.value = true
            poll?.cancel()
            poll = scope.launch {
                while (isActive) {
                    delay(100)
                    positionMs.value = KairosWeb.voicePositionMs(id).toLong().coerceIn(0, durationMs)
                    if (!KairosWeb.voicePlaying(id)) {
                        playing.value = false
                        break
                    }
                }
            }
        }

        override fun pause() {
            KairosWeb.voicePause(id)
            playing.value = false
            poll?.cancel()
        }

        override fun seek(ms: Long) {
            KairosWeb.voiceSeek(id, ms.toInt())
            positionMs.value = ms.coerceIn(0, durationMs)
        }

        override fun release() {
            poll?.cancel()
            KairosWeb.voiceRelease(id)
        }
    }
}

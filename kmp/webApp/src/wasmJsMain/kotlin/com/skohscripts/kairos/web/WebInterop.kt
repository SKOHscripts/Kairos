package com.skohscripts.kairos.web

import kotlin.js.Promise

/**
 * Fonctions navigateur de `kairos-web.js` (chargé par index.html avant
 * kairos.js), exposées sous `globalThis.KairosWeb`.
 */
@OptIn(ExperimentalWasmJsInterop::class)
external object KairosWeb : JsAny {
    fun opfsRead(name: String): Promise<JsString?>
    fun opfsWrite(name: String, text: String): Promise<JsAny?>
    fun opfsBackup(name: String, text: String, keep: Int): Promise<JsAny?>
    fun persist(): Promise<JsBoolean>
    fun storageState(): Promise<JsString>
    fun download(name: String, text: String, type: String)
    fun downloadBase64(name: String, base64: String, type: String)
    fun pickText(): Promise<JsString?>
    fun linkSupported(): Boolean
    fun linkState(): Promise<JsString>
    fun linkCreate(suggestedName: String, text: String): Promise<JsString?>
    fun linkOpen(): Promise<JsString?>
    fun linkAdopt(): Promise<JsBoolean>
    fun linkAuthorize(): Promise<JsBoolean>
    fun linkRead(): Promise<JsString?>
    fun linkWrite(text: String): Promise<JsBoolean>
    fun linkForget(): Promise<JsAny?>
    fun linkHashGet(): Promise<JsString?>
    fun linkHashSet(hash: String): Promise<JsAny?>
    fun notifyState(): String
    fun notifyRequest(): Promise<JsString>
    fun notify(title: String, body: String, tag: String): Boolean
    fun setTitle(prefix: String?)
    fun ring(dataUri: String)
    fun setLanguage(language: String)
    fun fetchText(url: String, timeoutMillis: Int, maxBytes: Int): Promise<WebFetchResult>
    fun imagesPick(max: Int, side: Int, maxBytes: Int, qualities: String): Promise<JsString>
    fun imagesPaste(max: Int, side: Int, maxBytes: Int, qualities: String): Promise<JsString>
    fun imagesTakePasted(max: Int, side: Int, maxBytes: Int, qualities: String): Promise<JsString>
    fun voiceSupported(): Boolean
    fun voiceStart(maxMs: Int): Promise<JsString>
    fun voiceElapsedMs(): Int
    fun voiceLevel(): Double
    fun voiceEnded(): Boolean
    fun voiceStop(): Promise<JsString>
    fun voiceCancel()
    fun voicePlay(id: Int, base64: String)
    fun voicePause(id: Int)
    fun voiceSeek(id: Int, ms: Int)
    fun voicePositionMs(id: Int): Int
    fun voicePlaying(id: Int): Boolean
    fun voiceRelease(id: Int)
}

/** Réponse de `KairosWeb.fetchText` (docs/spec/connexions-en-ligne.md § Web). */
@OptIn(ExperimentalWasmJsInterop::class)
external interface WebFetchResult : JsAny {
    val kind: String
    val status: Int
    val text: String
    val message: String
}

/** L'onglet est visible : le fichier lié n'est relu que dans ce cas (docs/spec/synchronisation.md § Fichier lié : cycle). */
@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("() => document.visibilityState === 'visible'")
external fun pageVisible(): Boolean

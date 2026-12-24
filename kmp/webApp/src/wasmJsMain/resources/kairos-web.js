// Fonctions navigateur de la version web de Kairos (docs/spec/export-import.md
// § Web version), appelées depuis Kotlin/Wasm (WebInterop.kt). Toutes les
// fonctions asynchrones rendent une Promise ; aucune ne lève d'exception vers
// Kotlin sauf mention contraire.
//
// - OPFS (Origin Private File System) : copie de travail des données, privée au
//   site, sans autorisation à demander.
// - Fichier lié (File System Access, Edge et Chrome) : copie des données dans un
//   vrai fichier choisi par l'utilisateur, à l'abri d'un nettoyage du
//   navigateur. Sa poignée est gardée dans IndexedDB entre deux visites ; le
//   navigateur redemande l'accord à chaque session (sauf « Autoriser à chaque
//   visite »).
(function () {
  "use strict";

  // Aucune police chez Google (docs/spec/web-fonts.md R3) : Compose 1.12 télécharge des polices Noto pour les caractères
  // qu'aucune police chargée n'a (un émoji, du chinois…), sans réglage pour l'en empêcher. Ses requêtes passent par
  // `fetch` : on les refuse ici, avant qu'elles partent. Compose réessaie plus tard (pause croissante) et le caractère
  // reste un carré vide, comme sur une police sans ce dessin. Les autres requêtes (liens de calendrier) passent.
  const FONT_HOSTS = ["fonts.gstatic.com", "fonts.googleapis.com"];
  const pageFetch = window.fetch.bind(window);
  window.fetch = function (input, init) {
    let host = "";
    try {
      host = new URL(typeof input === "string" ? input : (input && input.url) || String(input), location.href).hostname;
    } catch (e) {
      host = "";
    }
    if (FONT_HOSTS.includes(host)) {
      return Promise.reject(new TypeError("Kairos: no remote fonts (docs/spec/web-fonts.md)"));
    }
    return pageFetch(input, init);
  };

  // Images du dernier collage (Ctrl/Cmd+V), lues par imagesTakePasted ; le texte, lui, se colle comme avant.
  const pasted = { at: 0, blobs: [] };
  document.addEventListener("paste", (event) => {
    const items = Array.from((event.clipboardData && event.clipboardData.items) || []);
    pasted.blobs = items.filter((i) => i.kind === "file" && i.type.startsWith("image/")).map((i) => i.getAsFile()).filter(Boolean);
    pasted.at = Date.now();
  }, true);

  function blobToBase64(blob) {
    return new Promise((resolve, reject) => {
      const reader = new FileReader();
      reader.onload = () => resolve(String(reader.result).split(",")[1] || "");
      reader.onerror = () => reject(reader.error);
      reader.readAsDataURL(blob);
    });
  }

  // Une image réduite (docs/spec/notes-images.md § Web) : droite, `side` px au plus, sur fond blanc, en JPEG ; null si illisible.
  // Réencoder par le canevas retire toutes les métadonnées.
  async function encodeImage(blob, side, maxBytes, qualities) {
    try {
      const bitmap = await createImageBitmap(blob, { imageOrientation: "from-image" });
      let w = bitmap.width;
      let h = bitmap.height;
      const longest = Math.max(w, h);
      if (longest > side) {
        const scale = side / longest;
        w = Math.max(1, Math.round(w * scale));
        h = Math.max(1, Math.round(h * scale));
      }
      const canvas = new OffscreenCanvas(w, h);
      const ctx = canvas.getContext("2d");
      ctx.fillStyle = "#ffffff";
      ctx.fillRect(0, 0, w, h);
      ctx.imageSmoothingQuality = "high";
      ctx.drawImage(bitmap, 0, 0, w, h);
      bitmap.close();
      let out = null;
      for (const q of qualities.split(",").map(Number)) {
        out = await canvas.convertToBlob({ type: "image/jpeg", quality: q / 100 });
        if (out.size <= maxBytes) break;
      }
      return { mime: "image/jpeg", width: w, height: h, data: await blobToBase64(out) };
    } catch (e) {
      return null;
    }
  }

  async function encodeAll(blobs, side, maxBytes, qualities) {
    const images = [];
    let unreadable = 0;
    for (const blob of blobs) {
      const image = await encodeImage(blob, side, maxBytes, qualities);
      if (image) images.push(image); else unreadable++;
    }
    return JSON.stringify({ images, unreadable });
  }

  const DB_NAME = "kairos";
  const STORE = "handles";
  const LINK_KEY = "linked-file";
  // Empreinte du dernier texte écrit ou adopté (LinkHash, docs/spec/export-import.md § Linked file) : garde contre une
  // modification faite ailleurs.
  const HASH_KEY = "linked-hash";
  const JSON_TYPES = [{ description: "Kairos", accept: { "application/json": [".json"] } }];

  async function opfsDir(sub) {
    const root = await navigator.storage.getDirectory();
    return sub ? root.getDirectoryHandle(sub, { create: true }) : root;
  }

  async function writeHandle(handle, text) {
    const w = await handle.createWritable();
    await w.write(text);
    await w.close();
  }

  function idb() {
    return new Promise((resolve, reject) => {
      const req = indexedDB.open(DB_NAME, 1);
      req.onupgradeneeded = () => req.result.createObjectStore(STORE);
      req.onsuccess = () => resolve(req.result);
      req.onerror = () => reject(req.error);
    });
  }

  async function idbDo(mode, action) {
    const db = await idb();
    return new Promise((resolve, reject) => {
      const tx = db.transaction(STORE, mode);
      const req = action(tx.objectStore(STORE));
      req.onsuccess = () => resolve(req.result);
      req.onerror = () => reject(req.error);
    });
  }

  const getLink = () => idbDo("readonly", (s) => s.get(LINK_KEY)).catch(() => undefined);
  const setLink = (h) => idbDo("readwrite", (s) => s.put(h, LINK_KEY));
  const forgetLink = () => idbDo("readwrite", (s) => s.delete(LINK_KEY)).then(() => idbDo("readwrite", (s) => s.delete(HASH_KEY)));

  async function permission(handle, request) {
    const opts = { mode: "readwrite" };
    let state = await handle.queryPermission(opts);
    if (state !== "granted" && request) state = await handle.requestPermission(opts);
    return state;
  }

  // Notes vocales : l'enregistrement en cours et les lecteurs, par identifiant (docs/spec/notes-vocales.md § Web).
  const voice = { rec: null, players: new Map() };
  function encodeFloat(rec, frame) {
    const data = new AudioData({ format: "f32", sampleRate: 48000, numberOfFrames: frame.length, numberOfChannels: 1, timestamp: Math.round(rec.samples * 1e6 / 48000), data: frame });
    rec.encoder.encode(data);
    data.close();
    rec.samples += frame.length;
  }
  function closeInput(rec) {
    try { rec.node.disconnect(); } catch (e) {}
    try { rec.ctx.close(); } catch (e) {}
    rec.stream.getTracks().forEach((t) => t.stop());
  }

  globalThis.KairosWeb = {
    // --- OPFS -------------------------------------------------------------------
    async opfsRead(name) {
      try {
        const h = await (await opfsDir()).getFileHandle(name);
        return await (await h.getFile()).text();
      } catch (e) {
        return null;
      }
    },
    // Lève en cas d'échec : l'appelant le signale.
    async opfsWrite(name, text) {
      const h = await (await opfsDir()).getFileHandle(name, { create: true });
      await writeHandle(h, text);
    },
    // Sauvegarde datée dans backups/, garde les `keep` plus récentes. Lève en cas d'échec.
    async opfsBackup(name, text, keep) {
      const dir = await opfsDir("backups");
      await writeHandle(await dir.getFileHandle(name, { create: true }), text);
      const names = [];
      for await (const key of dir.keys()) names.push(key);
      names.sort().reverse();
      for (const old of names.slice(keep)) await dir.removeEntry(old);
    },
    // Stockage privé de la page (docs/spec/export-import.md R19, R20) : "ok" ; "insecure" sur une page en HTTP simple hors
    // localhost (ni contexte sécurisé, ni OPFS) ; "refused" quand la fonction existe mais que le navigateur refuse son appel
    // (fenêtre de navigation privée de Firefox). Seul l'appel lui-même le dit : on le tente, sans rien écrire.
    async storageState() {
      if (!(window.isSecureContext && navigator.storage && typeof navigator.storage.getDirectory === "function")) return "insecure";
      try {
        await navigator.storage.getDirectory();
        return "ok";
      } catch (e) {
        return "refused";
      }
    },
    async persist() {
      try {
        return navigator.storage && navigator.storage.persist ? await navigator.storage.persist() : false;
      } catch (e) {
        return false;
      }
    },

    // --- Fichiers ponctuels (export, import) ------------------------------------
    download(name, text, type) {
      globalThis.KairosWeb.downloadBlob(name, new Blob([text], { type }));
    },
    downloadBase64(name, base64, type) {
      const binary = atob(base64);
      const bytes = new Uint8Array(binary.length);
      for (let i = 0; i < binary.length; i++) bytes[i] = binary.charCodeAt(i);
      globalThis.KairosWeb.downloadBlob(name, new Blob([bytes], { type }));
    },
    downloadBlob(name, blob) {
      const url = URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      a.download = name;
      document.body.appendChild(a);
      a.click();
      a.remove();
      setTimeout(() => URL.revokeObjectURL(url), 10000);
    },
    pickText() {
      return new Promise((resolve) => {
        const input = document.createElement("input");
        input.type = "file";
        input.accept = ".json,.ics,application/json,text/calendar";
        input.onchange = async () => {
          const f = input.files && input.files[0];
          resolve(f ? await f.text() : null);
        };
        input.oncancel = () => resolve(null);
        input.click();
      });
    },

    // --- Images des notes (docs/spec/notes-images.md § Web) ---------------------------
    // Le navigateur décode, tourne (orientation EXIF) et réduit lui-même : rien de plus dans le paquet wasm. Chaque fonction
    // rend le JSON {"images":[{mime,width,height,data}], "unreadable":n} ; `side`, `maxBytes` et `qualities` viennent de
    // ImageBudget (Kotlin), seule source de ces nombres.
    imagesPick(max, side, maxBytes, qualities) {
      return new Promise((resolve) => {
        const input = document.createElement("input");
        input.type = "file";
        input.accept = "image/png,image/jpeg,image/webp,image/gif,image/bmp";
        input.multiple = true;
        input.onchange = async () => {
          const files = Array.from(input.files || []).slice(0, max);
          resolve(await encodeAll(files, side, maxBytes, qualities));
        };
        input.oncancel = () => resolve(JSON.stringify({ images: [], unreadable: 0 }));
        input.click();
      });
    },
    // Entrée « Coller depuis le presse-papiers » : l'API Clipboard, que le navigateur peut faire autoriser à la première fois.
    async imagesPaste(max, side, maxBytes, qualities) {
      const blobs = [];
      try {
        const items = await navigator.clipboard.read();
        for (const item of items) {
          const type = item.types.find((t) => t.startsWith("image/"));
          if (type) blobs.push(await item.getType(type));
        }
      } catch (e) {
        // Refus, API absente (Firefox ancien) ou presse-papiers vide : pas d'image.
      }
      return encodeAll(blobs.slice(0, max), side, maxBytes, qualities);
    },
    // Ctrl/Cmd+V dans le champ : les images de l'événement « paste » (sans autorisation), qui suit l'appui de la touche. On
    // l'attend un court instant.
    async imagesTakePasted(max, side, maxBytes, qualities) {
      const since = Date.now();
      while (Date.now() - since < 400 && (pasted.at < since - 50 || pasted.blobs.length === 0)) {
        await new Promise((r) => setTimeout(r, 25));
      }
      const blobs = pasted.at >= since - 50 ? pasted.blobs.slice(0, max) : [];
      pasted.blobs = [];
      return encodeAll(blobs, side, maxBytes, qualities);
    },

    // --- Fichier lié ------------------------------------------------------------
    linkSupported() {
      return typeof window.showSaveFilePicker === "function" && typeof window.showOpenFilePicker === "function";
    },
    // "none" | "granted:<nom>" | "prompt:<nom>"
    async linkState() {
      const h = await getLink();
      if (!h) return "none";
      try {
        return (await permission(h, false)) === "granted" ? "granted:" + h.name : "prompt:" + h.name;
      } catch (e) {
        return "none";
      }
    },
    // Nouveau fichier : écrit `text`, garde la poignée. Rend le nom, ou null si annulé.
    async linkCreate(suggestedName, text) {
      let h;
      try {
        h = await window.showSaveFilePicker({ suggestedName, types: JSON_TYPES });
      } catch (e) {
        return null;
      }
      await writeHandle(h, text);
      await setLink(h);
      return h.name;
    },
    // Fichier existant : rend "<nom>\n<contenu>", ou null si annulé. La poignée
    // n'est gardée qu'après confirmation (linkAdopt).
    async linkOpen() {
      let handles;
      try {
        handles = await window.showOpenFilePicker({ types: JSON_TYPES, multiple: false });
      } catch (e) {
        return null;
      }
      const h = handles[0];
      globalThis.KairosWeb._pending = h;
      return h.name + "\n" + (await (await h.getFile()).text());
    },
    async linkAdopt() {
      const h = globalThis.KairosWeb._pending;
      globalThis.KairosWeb._pending = null;
      if (!h) return false;
      if ((await permission(h, true)) !== "granted") return false;
      await setLink(h);
      return true;
    },
    // Demande l'accord (geste de l'utilisateur requis). Rend true si accordé.
    async linkAuthorize() {
      const h = await getLink();
      if (!h) return false;
      try {
        return (await permission(h, true)) === "granted";
      } catch (e) {
        return false;
      }
    },
    async linkRead() {
      const h = await getLink();
      if (!h || (await permission(h, false)) !== "granted") return null;
      return await (await h.getFile()).text();
    },
    // Oublie la poignée et l'empreinte : le fichier reste tel quel.
    async linkForget() {
      try {
        await forgetLink();
      } catch (e) {
        // Rien à oublier.
      }
    },
    async linkHashGet() {
      return (await idbDo("readonly", (s) => s.get(HASH_KEY)).catch(() => undefined)) || null;
    },
    async linkHashSet(hash) {
      try {
        await idbDo("readwrite", (s) => s.put(hash, HASH_KEY));
      } catch (e) {
        // Sans empreinte gardée, la prochaine visite prendra le fichier pour modifié ailleurs : sans perte.
      }
    },
    // Rend true si écrit, false si l'accord manque ou si l'écriture échoue.
    async linkWrite(text) {
      const h = await getLink();
      if (!h) return false;
      try {
        if ((await permission(h, false)) !== "granted") return false;
        await writeHandle(h, text);
        return true;
      } catch (e) {
        return false;
      }
    },

    // --- Lien ICS (docs/spec/connexions-en-ligne.md § Web) --------------------
    // GET sans aucun en-tête ajouté (requête CORS simple, sans requête préliminaire), sans cookie ni référent ; redirections suivies
    // par le navigateur. Corps lu en flux et coupé au-delà de `maxBytes`. Ne lève jamais : rend { kind, status, text, message }, kind
    // valant "ok", "network" (dont un serveur sans Access-Control-Allow-Origin, que le navigateur ne distingue pas), "timeout",
    // "toobig" ou "invalid" (adresse refusée par le navigateur).
    async fetchText(url, timeoutMillis, maxBytes) {
      const controller = new AbortController();
      const timer = setTimeout(() => controller.abort(), timeoutMillis);
      try {
        const response = await fetch(url, {
          method: "GET",
          credentials: "omit",
          cache: "no-store",
          referrerPolicy: "no-referrer",
          redirect: "follow",
          signal: controller.signal,
        });
        const reader = response.body ? response.body.getReader() : null;
        const decoder = new TextDecoder("utf-8");
        let size = 0;
        let text = "";
        while (reader) {
          const { done, value } = await reader.read();
          if (done) break;
          size += value.byteLength;
          if (size > maxBytes) {
            controller.abort();
            return { kind: "toobig", status: response.status, text: "", message: "" };
          }
          text += decoder.decode(value, { stream: true });
        }
        text += decoder.decode();
        return { kind: "ok", status: response.status, text: text, message: "" };
      } catch (e) {
        const name = e && e.name ? e.name : "Error";
        const kind = name === "AbortError" ? "timeout" : name === "SyntaxError" ? "invalid" : "network";
        return { kind: kind, status: 0, text: "", message: name + ": " + (e && e.message ? e.message : "") };
      } finally {
        clearTimeout(timer);
      }
    },

    // --- Chrono (docs/spec/temps-reel-chrono.md § Web) ---------------------
    // État des notifications : "granted", "denied", "default", ou "unavailable"
    // (API absente ou page hors contexte sécurisé).
    notifyState() {
      if (!("Notification" in window) || !window.isSecureContext) return "unavailable";
      return Notification.permission;
    },
    async notifyRequest() {
      try {
        return await Notification.requestPermission();
      } catch (e) {
        return "unavailable";
      }
    },
    // Rend true si la notification a pu être créée.
    notify(title, body, tag) {
      try {
        if (!("Notification" in window) || Notification.permission !== "granted") return false;
        new Notification(title, { body: body, tag: tag });
        return true;
      } catch (e) {
        return false;
      }
    },
    // Titre de l'onglet : préfixe (chrono qui tourne, alerte) devant le titre de la page.
    setTitle(prefix) {
      if (!window.__kairosTitle) window.__kairosTitle = document.title;
      document.title = prefix ? prefix + " · " + window.__kairosTitle : window.__kairosTitle;
    },
    // Langue de l'interface choisie (« fr » ou « en ») : Compose et ses ressources lisent navigator.language(s), que
    // la surcharge redirige (docs/spec/i18n.md § Choix de la langue). Appelée avant que l'interface les lise.
    setLanguage(language) {
      try {
        Object.defineProperty(navigator, "language", { get: () => language, configurable: true });
        Object.defineProperty(navigator, "languages", { get: () => [language], configurable: true });
        document.documentElement.lang = language;
      } catch (e) {
        // Navigateur qui refuse la surcharge : l'interface garde la langue du navigateur.
      }
    },
    // --- Notes vocales (docs/spec/notes-vocales.md § Web) ------------------------------------
    // Micro par getUserMedia, trames PCM par un AudioWorklet, encodage Opus par WebCodecs (AudioEncoder) ; Kotlin enveloppe les
    // paquets dans l'Ogg (OggOpus, code commun). Lecture par un élément <audio> sur un Blob audio/ogg. Kotlin interroge l'état
    // toutes les 100 ms (durée, niveau, fin) : pas de rappel vers le wasm.
    voiceSupported() {
      return !!(window.isSecureContext && navigator.mediaDevices && navigator.mediaDevices.getUserMedia &&
        typeof AudioEncoder === "function" && typeof AudioWorkletNode === "function");
    },
    async voiceStart(maxMs) {
      if (voice.rec) return "busy";
      const config = { codec: "opus", sampleRate: 48000, numberOfChannels: 1, bitrate: 16000, opus: { application: "voip", frameDuration: 20000 } };
      try {
        if (!(await AudioEncoder.isConfigSupported(config)).supported) return "error";
      } catch (e) {
        return "error";
      }
      let stream;
      try {
        stream = await navigator.mediaDevices.getUserMedia({ audio: { channelCount: 1, echoCancellation: true, noiseSuppression: true } });
      } catch (e) {
        return "denied";
      }
      const rec = { stream, packets: [], preSkip: 312, samples: 0, level: 0, ended: false, max: Math.round(maxMs * 48), failed: false };
      rec.encoder = new AudioEncoder({
        output: (chunk, meta) => {
          const bytes = new Uint8Array(chunk.byteLength);
          chunk.copyTo(bytes);
          rec.packets.push(bytes);
          // La description du décodeur est l'en-tête OpusHead : on y lit l'amorce (octets 10 et 11).
          const d = meta && meta.decoderConfig && meta.decoderConfig.description;
          if (d && d.byteLength >= 12) {
            const head = new Uint8Array(d.buffer || d, d.byteOffset || 0, d.byteLength);
            rec.preSkip = head[10] | (head[11] << 8);
          }
        },
        error: () => { rec.failed = true; rec.ended = true; },
      });
      rec.encoder.configure(config);
      rec.ctx = new AudioContext({ sampleRate: 48000 });
      const source = "registerProcessor('kairos-voice', class extends AudioWorkletProcessor {" +
        "process(inputs) { const c = inputs[0] && inputs[0][0]; if (c) this.port.postMessage(c.slice(0)); return true; } });";
      const url = URL.createObjectURL(new Blob([source], { type: "text/javascript" }));
      try {
        await rec.ctx.audioWorklet.addModule(url);
      } finally {
        URL.revokeObjectURL(url);
      }
      rec.node = new AudioWorkletNode(rec.ctx, "kairos-voice");
      rec.node.port.onmessage = (e) => {
        if (rec.ended) return;
        let frame = e.data;
        const room = rec.max - rec.samples;
        if (frame.length > room) frame = frame.slice(0, room);
        if (frame.length === 0) { rec.ended = true; return; }
        let sum = 0;
        for (let i = 0; i < frame.length; i++) sum += frame[i] * frame[i];
        // La parole tourne autour de -20 dBFS : ×4 la remet au milieu de la barre (comme PcmRecording, Kotlin).
        rec.level = Math.min(1, Math.sqrt(sum / frame.length) * 4);
        encodeFloat(rec, frame);
        if (rec.samples >= rec.max) rec.ended = true;
      };
      rec.ctx.createMediaStreamSource(stream).connect(rec.node);
      voice.rec = rec;
      return "ok";
    },
    voiceElapsedMs() { return voice.rec ? Math.floor(voice.rec.samples / 48) : 0; },
    voiceLevel() { return voice.rec ? voice.rec.level : 0; },
    voiceEnded() { return voice.rec ? voice.rec.ended : false; },
    // Arrête et rend {"packets":[base64…],"samples":n,"preSkip":n}, ou "" sans rien d'enregistré. Du silence complète la
    // dernière trame et couvre l'amorce, sans quoi la fin manquerait au décodage.
    async voiceStop() {
      const rec = voice.rec;
      if (!rec) return "";
      voice.rec = null;
      closeInput(rec);
      if (rec.failed || rec.samples === 0) { try { rec.encoder.close(); } catch (e) {} return ""; }
      const samples = rec.samples;
      encodeFloat(rec, new Float32Array(rec.preSkip + 1920));
      try { await rec.encoder.flush(); } catch (e) { return ""; }
      try { rec.encoder.close(); } catch (e) {}
      const b64 = rec.packets.map((p) => { let s = ""; for (let i = 0; i < p.length; i++) s += String.fromCharCode(p[i]); return btoa(s); });
      return JSON.stringify({ packets: b64, samples, preSkip: rec.preSkip });
    },
    voiceCancel() {
      const rec = voice.rec;
      if (!rec) return;
      voice.rec = null;
      closeInput(rec);
      try { rec.encoder.close(); } catch (e) {}
    },
    voicePlay(id, base64) {
      let a = voice.players.get(id);
      if (!a) {
        const bin = atob(base64);
        const bytes = new Uint8Array(bin.length);
        for (let i = 0; i < bin.length; i++) bytes[i] = bin.charCodeAt(i);
        a = new Audio(URL.createObjectURL(new Blob([bytes], { type: "audio/ogg" })));
        voice.players.set(id, a);
      }
      a.play().catch(() => {});
    },
    voicePause(id) { const a = voice.players.get(id); if (a) a.pause(); },
    voiceSeek(id, ms) { const a = voice.players.get(id); if (a) a.currentTime = ms / 1000; },
    voicePositionMs(id) { const a = voice.players.get(id); return a ? Math.floor(a.currentTime * 1000) : 0; },
    voicePlaying(id) { const a = voice.players.get(id); return !!a && !a.paused && !a.ended; },
    voiceRelease(id) {
      const a = voice.players.get(id);
      if (!a) return;
      a.pause();
      URL.revokeObjectURL(a.src);
      voice.players.delete(id);
    },

    // Cloche d'une alerte du chrono (docs/spec/temps-reel-chrono.md § Cloches), si activée dans les réglages.
    ring(dataUri) {
      try {
        new Audio(dataUri).play().catch(() => {});
      } catch (e) {
        // Pas de son possible (aucun geste récent, pas de sortie) : le bandeau et la notification suffisent.
      }
    },
  };
})();

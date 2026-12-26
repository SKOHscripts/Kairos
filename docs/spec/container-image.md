# Container image of the web version

_Role: let a self-hoster serve the web version of Kairos on their own machine with `docker compose up -d`, choose the
version they run and update it like their other services, without depending on GitHub Pages. Files covered:
`packaging/docker/Dockerfile`, `packaging/docker/nginx.conf`, `packaging/docker/compose.yaml`,
`packaging/docker/compose.https.yaml`, `packaging/docker/check-image.cjs`, `packaging/docker/.gitignore`,
`.github/workflows/kmp-image.yml`, `.github/workflows/kmp-release.yml` (job `image`), `.github/dependabot.yml`,
`kmp/ui/.../guide/FeatureCatalog.kt` (card `self_hosted`), the strings `card_self_hosted_*` (six languages),
`site/pages/en/install.md` and `site/pages/fr/install.md` (§ Your own server / Ton propre serveur),
`site/pages/en/features.md` and `site/pages/fr/features.md`, `kmp/tools/image_tags.py`. Tests:
`packaging/docker/check-image.cjs` (run by `kmp-image.yml`), the start checks of `kmp-image.yml`,
`kmp/tools/test_image_tags.py`, `FeatureCatalogTest`, `StringsParityTest`._

Status: implemented on 2026-12-21, for 4.9.0; the first image is published by the release of `v4.9.0`. The follow-ups
of its review (moving tags, a package that cannot be read, compression behind a proxy, R13) on 2026-12-24, for 4.11.0.
Tickets: #360 (work), #341 (a user's request), #371 (follow-ups).

## 1. Business need

### Problem and goal

The web version is a static bundle (`Kairos-web.zip`, attached to each release, also served at
<https://skohscripts.github.io/Kairos/app/>). To host it at home today, a user downloads the zip, installs a web server,
configures it, and starts again at each version. Self-hosters run their services with Docker Compose and expect
`docker compose up -d`, a version they choose, and an update by `docker compose pull`.

Owner's decision of 2026-12-19 (#360): the container **only serves the web version**. Tasks stay in the browser, as
they do today; nothing is stored on the server. Storing tasks on a server would reopen "no account, no server"
(`modele-donnees.md`).

One trap comes with self-hosting: the browser gives no private storage (OPFS) to a page served over plain HTTP, except on
`localhost`. Opening `http://<address of the NAS>:8080`, the first thing a self-hoster does, loses every task at the
next reload. The image, its Compose file and its documentation must steer the user to `localhost` or HTTPS, and the
application must say so (#360, done in `export-import.md`).

### Users and roles

- **Self-hoster**: runs the image on their machine, a NAS or a Raspberry Pi, with Docker or Docker Compose.
- **Visitor**: opens the page the self-hoster serves; same role as a visitor of the online version.
- **Owner**: publishes the image through the release workflow.

### Requirements

- **R1.** When a version of Kairos is released, Kairos publishes an image `ghcr.io/skohscripts/kairos` for `linux/amd64`
  and `linux/arm64` whose content is the `Kairos-web.zip` of that release, not a second build.
- **R2.** When the image is started (`docker compose up -d` with `compose.yaml`, or `docker run`), it serves the web
  version at `http://localhost:8080`, and the application loads.
- **R3.** When the page is opened on `localhost` or over HTTPS, the data that Kairos writes in the browser is still there
  after a reload; the container itself stores nothing.
- **R4.** When the served application runs, no request leaves the address of the container (no fonts, no scripts from
  another site; `web-fonts.md`).
- **R5.** When a new version of the image replaces the old one, the browser shows the new version at the next opening of
  the page, without clearing its cache.
- **R6.** When a version is published, the image carries the tag `X.Y.Z`; a final version also carries `X.Y` unless a
  newer final version of the same minor exists, and `latest` unless a newer final version exists; a beta carries only
  its own tag. The image is published by the release workflow, after the release (also when
  the tag was pushed by hand), by the republication of R8 and by a manual run of the image workflow, with the right to
  write packages on that job only; the token reaches only the steps that read the release and log in to the registry.
- **R7.** When a self-hoster copies `compose.yaml`, it binds the port to `127.0.0.1` (a secure context, so data is
  kept), and `compose.https.yaml` shows the same service behind an HTTPS reverse proxy that gets its certificate by
  itself.
- **R8.** When the base image gets a new release (a security fix), Dependabot proposes its new digest; once merged, the
  image of the latest final version is rebuilt on that base and republished under the same tags, if it had been
  published before.
- **R9.** When the container runs, nginx runs as a non-root user (uid 101) on port 8080, with a read-only root file
  system, no capability and no privilege escalation possible.
- **R10.** When the image is inspected, it gives its source (`org.opencontainers.image.source`), its licence
  (`AGPL-3.0-or-later`) and its version.
- **R11.** When a pull request changes the image, its workflow, the web version (`kmp/webApp/`), the versions of the
  dependencies (`kmp/gradle/libs.versions.toml`: a Compose update, `web-fonts.md` R3) or `image_tags.py`, the CI builds the web version of the branch, builds
  both images, starts them, checks R2 to R4 and R9 in a headless Chromium (amd64) and by HTTP (arm64, under QEMU), and
  publishes nothing.
- **R12.** When the user reads the Install page of the site, or the feature card `self_hosted` ("Your own server
  (Docker)", Settings chapter, web only, `since` 4.9.0), they find the commands, why HTTPS or `localhost` is needed, how to
  choose and update the version, where the data lives and how to bring over the tasks entered on another address
  (export, then import).
- **R13.** When the image is served behind a reverse proxy, the Wasm modules, the scripts and the other texts are still
  sent compressed, and the answer says that it depends on what the browser accepts (`Vary: Accept-Encoding`).

### Business rules and data

- **Tags**: `X.Y.Z` for every version; `X.Y` and `latest` for final versions only (`X.Y.0-beta.N` gets only its own tag),
  and never moved back: publishing 4.9.0 again once 4.10.0 is out writes `4.9.0` and `4.9`, publishing it once 4.9.1 is
  out writes `4.9.0` alone. The versions compared are the published releases of the repository, as numbers (4.10 is
  after 4.9). A republication (R8) writes the same tags as the version had.
- **Port**: 8080 in the container (the unprivileged base cannot open a port below 1024); `compose.yaml` publishes it on
  `127.0.0.1:8080`.
- **Cache**: files with a fixed name (`index.html`, `kairos.js`, `kairos-web.js`, `composeResources/`, `fonts/`…) are sent
  with `Cache-Control: no-cache`, so the browser revalidates them at each opening (nginx answers `304` when nothing
  changed); the Wasm modules named by their content hash (20 hexadecimal digits) are sent with
  `Cache-Control: public, max-age=31536000, immutable`.
- **Headers**: `X-Content-Type-Options: nosniff` and `Referrer-Policy: no-referrer` on every answer; no server version
  (`server_tokens off`); gzip for Wasm, scripts, styles, JSON, fonts and text.
- **Where the data lives**: in the browser, tied to the address of the page (`http://localhost:8080`,
  `https://kairos.example.org` and the online version are three separate stores). Export, then import, moves them; a
  linked file (`synchronisation.md`) shares them.

### Errors and edge cases

- **Plain HTTP on another address**: the application works but keeps nothing; it says so at start, in place of a raw
  error (`export-import.md`, #360). The Compose file avoids the case by binding to `127.0.0.1`.
- **Release without `Kairos-web.zip`** (an old tag): `kmp-image.yml` fails at the download; nothing is published.
- **Base image changed before the first image exists** (merge of this work before `v4.9.0`): the push to `main` finds no
  image of the latest final version, builds nothing and publishes nothing (R8).
- **Publication fails** after a release: the release stays; the image is published again by starting "Kairos image" by
  hand with the version.
- **The image of the latest final version cannot be read** at a republication (R8), for another reason than its absence
  (the registry refuses or does not answer): the workflow fails and gives the registry's answer, instead of skipping the
  republication. A package that is still private is read with the workflow's token, so it no longer passes for an
  absent image. Only an answer "not found" or "manifest unknown" counts as an absent image.
- **arm64 under QEMU is slow**: the start check waits up to 60 s for an answer.

### Non-functional requirements

- **Security**: non-root, read-only file system, no capability (R9); base pinned by digest (R8); the only write right of
  the workflow is `packages: write` on its publishing job (R6).
- **Privacy**: no request to another site (R4); no telemetry, no log sent anywhere (nginx writes its access log to the
  container's standard output only).
- **Licence**: AGPL-3.0-or-later for Kairos; the base image keeps its own licences (nginx: BSD-2-Clause).
- **Size**: the image is the base (about 12 MB) plus the web bundle; no build tool inside.

### Success criteria

- R1, R6: `kmp-image.yml` downloads `Kairos-web.zip` of the release and pushes both platforms with the tags of R6
  (manual: checked at the release of `v4.9.0`, two platforms in `docker buildx imagetools inspect`); each image tried
  is of its architecture (`uname -m` in the start checks).
- R6, the tags: `kmp/tools/test_image_tags.py::ImageTagsTest::test_the_newest_final_version_moves_every_tag`,
  `test_an_older_version_does_not_take_the_moving_tags_back`,
  `test_the_newest_patch_of_an_older_minor_keeps_its_minor_tag`, `test_a_beta_only_carries_its_own_tag`,
  `test_versions_compare_as_numbers`, `test_an_invalid_version_is_refused`, `test_the_command_writes_the_full_names`.
- R2, R3, R4: `packaging/docker/check-image.cjs` (the application loads, `kairos.json` is written in OPFS and a witness
  file survives a reload, no request outside the container's origin), run by `kmp-image.yml` on amd64; checked on
  2026-12-21 against the image built from this branch.
- R5: the start checks of `kmp-image.yml` (`Content-Type` and `immutable` on the hashed Wasm module, `no-cache` on the
  page), on both platforms.
- R7: manual: `compose.yaml` started on 2026-12-21 (read-only, no capability); `compose.https.yaml` is an example, read
  in review.
- R8: manual: the `push` path of `kmp-image.yml`, at the first Dependabot update after `v4.9.0`; its reading of the
  registry with the workflow's token (2026-12-24, #371) runs for the first time at the merge of that change, which
  touches `packaging/docker/`: Docker does not run in the development environment.
- R9: the start checks of `kmp-image.yml` (`id -u` is 101 in both containers, started with `--read-only`,
  `--cap-drop ALL`, `no-new-privileges`).
- R10: manual: `docker inspect` of the image built on 2026-12-21.
- R11: `kmp-image.yml` on this pull request.
- R13: the start checks of `kmp-image.yml`, on both platforms (the Wasm module asked with `Accept-Encoding: gzip` and a
  `Via` header comes back with `Content-Encoding: gzip` and `Vary: Accept-Encoding`); checked on 2026-12-24 with
  `nginx.conf` in an nginx 1.24 outside a container: the two Wasm modules of 4.11.0 leave as 7.2 MB instead of 20.4 MB,
  where the former configuration sent them whole to a proxy.
- R12: `FeatureCatalogTest` (card, bullet and table line), `StringsParityTest` (strings in six languages),
  `make_site_pages.py --check` (pages and their links).

### Out of scope / deferred

- Storing or sharing tasks on the server, accounts (decision of 2026-12-19; reopening it would reopen "no account, no
  server").
- The desktop application in a container.
- Other registries (Docker Hub): GHCR alone, next to the releases, until someone asks.
- TLS inside the image: the reverse proxy does it (R7).

## 2. Technical solution

### Design

- **Image** (`packaging/docker/Dockerfile`): `FROM nginxinc/nginx-unprivileged:1.30-alpine-slim@sha256:…` (nginx's stable
  branch, unprivileged, pinned by digest), OCI labels with `VERSION` as a build argument, the sample pages of nginx
  removed, `nginx.conf` as `/etc/nginx/conf.d/default.conf`, the unzipped bundle (`web/`, ignored by git) as
  `/usr/share/nginx/html/`, `EXPOSE 8080`, a `HEALTHCHECK` with the `wget` of the base.
- **Server** (`packaging/docker/nginx.conf`): one `server` on 8080; `location /` (`try_files`, `no-cache`), a regex
  location for the hashed Wasm modules (`immutable`), `location /fonts/` (adds the `font/ttf` type that nginx's
  `mime.types` lacks). Each location repeats the security headers, because an `add_header` in a location drops the ones
  of the server. `gzip_proxied any` and `gzip_vary on` (R13): by default nginx compresses nothing for a request that
  came through a proxy (it carries a `Via` header).
- **Compose**: `compose.yaml` (one service, `127.0.0.1:8080:8080`, `read_only`, `tmpfs: /tmp` for nginx's PID and
  temporary files, `cap_drop: ALL`, `no-new-privileges`, `restart: unless-stopped`); `compose.https.yaml` adds Caddy
  (`caddy reverse-proxy --from kairos.example.org --to kairos:8080`, ports 80 and 443, volume for its certificates).
- **Workflow** (`.github/workflows/kmp-image.yml`), one job `image`:
  1. *Version and source*: on a pull request, `pr-<sha>`, built from the branch, not published; otherwise the given
     version or the latest final release, published unless a push to `main` (no version given: the release of a tag
     pushed by hand also arrives as a `push`, with its version) finds no image of that version yet, in which case
     nothing is built or tried either. For that reading only, the step logs in to GHCR and out again: a private package
     is seen, and a failure that is not "not found" stops the job. The tags of R6 come from
     `kmp/tools/image_tags.py <image> <version>`, which reads the tags of the published releases on its standard input
     (`gh api --paginate …/releases`, drafts left out).
  2. *Content*: `gh release download v<version> --pattern Kairos-web.zip`, or `:webApp:wasmJsBrowserDistribution` on a
     pull request; unzipped into `packaging/docker/web`.
  3. *Checks*: `docker buildx build --load` per platform; both containers started with the options of R9; HTTP checks
     (page, `application/wasm`, the cache headers, `Content-Encoding: gzip` and `Vary` of the Wasm module asked with a
     `Via` header, `id -u` = 101, `uname -m` = `x86_64` and `aarch64`); `check-image.cjs` in Chromium (Playwright
     1.63.0) on amd64.
  4. *Publication*: `docker/login-action` to GHCR with the workflow token, then one `docker buildx build --platform
     linux/amd64,linux/arm64 --push` with every tag.
  Triggers: `workflow_call` (from the release), `workflow_dispatch`, `push` to `main` on `packaging/docker/**`,
  `pull_request` on `packaging/docker/**`, the workflow, `kmp/webApp/**`, `kmp/gradle/libs.versions.toml` and
  `kmp/tools/image_tags.py`.
- **Release** (`kmp-release.yml`): job `image`, after `release`, on a tag only, calls `kmp-image.yml` with the version and
  `packages: write`.
- **Dependabot** (`.github/dependabot.yml`): the `docker` ecosystem in `/packaging/docker`, weekly.
- **Check script** (`packaging/docker/check-image.cjs`): opens the page, waits for the loading block of `index.html` to
  go, waits up to 60 s for `kairos.json` in OPFS, types a task in the first-task dialog (the fonts, `web-fonts.md`),
  writes a witness file, reloads, checks both files and the number of tasks, and fails on any request whose origin is
  not the container's, or on a storage error in the console; then it opens the page under a name other than
  `localhost` and with a storage that refuses its call (`export-import.md` R19, R20). Compose draws in a canvas: the
  script finds the buttons and the fields in the accessibility elements that Compose puts in the page (a text, or the
  identifier `edit-field-TITLE`), and clicks at their place. A script injected before the page's own records what the
  application asks through `window.fetch` and which files it writes through `KairosWeb.opfsWrite`.
- **Card** (`FeatureCatalog.kt`): `self_hosted`, after `web_version`, icon `Web`, opens Settings → Data, `since = "4.9.0"`,
  `platforms = setOf(Platform.WEB)`; its bullet in "Features in detail" and its line in "Feature list" of both features
  pages; `README_FEATURES` links them.

### Data model and migrations

None: the container stores nothing.

### Interfaces

- Image: `ghcr.io/skohscripts/kairos:<X.Y.Z | X.Y | latest>`, port 8080/tcp, user 101, labels
  `org.opencontainers.image.{title,description,source,url,documentation,licenses,version}`.
- Workflow "Kairos image": input `version` (`X.Y.Z` or `X.Y.0-beta.N`, empty for the latest final release).
- `python3 kmp/tools/image_tags.py <image> <version> < released-tags`: the image names with their tags, separated by
  commas; exit 1 on an invalid version.
- `node packaging/docker/check-image.cjs <url>`: exit 0 with a one-line summary, or 1 with the first failed check.

### Traceability

| Req. | Code | Tests |
|------|------|-------|
| R1 | `.github/workflows/kmp-image.yml` (content from the release); `kmp-release.yml` (job `image`) | manual at `v4.9.0`; start checks of `kmp-image.yml` (`uname -m` of each image) |
| R2 | `packaging/docker/Dockerfile`; `packaging/docker/nginx.conf`; `packaging/docker/compose.yaml` | `packaging/docker/check-image.cjs`; start checks of `kmp-image.yml` |
| R3 | `packaging/docker/compose.yaml` (`127.0.0.1`) | `packaging/docker/check-image.cjs` |
| R4 | `web-fonts.md` (no remote font); `packaging/docker/nginx.conf` (only the bundle) | `packaging/docker/check-image.cjs` |
| R5 | `packaging/docker/nginx.conf` (`Cache-Control`) | start checks of `kmp-image.yml` (`Cache-Control` of the page and of the Wasm module) |
| R6 | `kmp/tools/image_tags.py::tags`; `.github/workflows/kmp-image.yml` (tags, `packages: write`) | `kmp/tools/test_image_tags.py::ImageTagsTest::test_the_newest_final_version_moves_every_tag`, `test_an_older_version_does_not_take_the_moving_tags_back`, `test_the_newest_patch_of_an_older_minor_keeps_its_minor_tag`, `test_a_beta_only_carries_its_own_tag`, `test_versions_compare_as_numbers`, `test_an_invalid_version_is_refused`, `test_the_command_writes_the_full_names`; manual at `v4.9.0` |
| R7 | `packaging/docker/compose.yaml`; `packaging/docker/compose.https.yaml` | manual |
| R8 | `.github/dependabot.yml`; `.github/workflows/kmp-image.yml` (`push`) | manual |
| R9 | `packaging/docker/Dockerfile` (base, `USER 101`); `packaging/docker/compose.yaml` | start checks of `kmp-image.yml` |
| R10 | `packaging/docker/Dockerfile` (`LABEL`) | manual `docker inspect` |
| R11 | `.github/workflows/kmp-image.yml` (`pull_request`) | `kmp-image.yml` on the pull request |
| R12 | `FeatureCatalog.kt` (card `self_hosted`); `site/pages/en/install.md`, `site/pages/fr/install.md`; `site/pages/en/features.md`, `site/pages/fr/features.md` | `FeatureCatalogTest`; `StringsParityTest` |
| R13 | `packaging/docker/nginx.conf` (`gzip_proxied`, `gzip_vary`) | start checks of `kmp-image.yml` (the Wasm module asked with a `Via` header) |

### Decisions and pitfalls

- **Serve only, no storage** (owner, 2026-12-19, #360): the tasks stay in the browser; a server store would reopen "no
  account, no server".
- **nginx unprivileged, stable branch** (owner's choice of 2026-12-21 among nginx, Caddy and static-web-server): small,
  known to self-hosters, non-root by default; HTTPS is left to the reverse proxy. Caddy only appears in the example.
- **The base comes from Docker Hub**, not from `ghcr.io/nginxinc/nginx-unprivileged`, whose copy stopped at nginx 1.26
  (March 2025): it would never get a security fix.
- **Docker actions at v4** (2026-12-26, #388): `docker/setup-qemu-action`, `docker/setup-buildx-action` and
  `docker/login-action` are on their first major that runs on Node.js 24; v3 targets Node.js 20, which GitHub retires.
  v4 of `setup-buildx-action` also removes deprecated inputs and outputs: `kmp-image.yml` uses none. Pitfall: a pull
  request runs the first two, never the login, which only a published image proves.
- **Digest updates by Dependabot**, republication by the `push` path (2026-12-21): a pinned digest alone would never
  move; a weekly rebuild without a pinned digest would not be reproducible. Rejected: a scheduled rebuild.
- **The release zip, never a second build** (#360): the image is exactly what the release attaches; the pull-request
  path builds from the branch only to test the image of unreleased code.
- **`127.0.0.1` in `compose.yaml`** (2026-12-21): a port published on every interface invites `http://<NAS>:8080`,
  where nothing is kept. The user opens it to the network on purpose, behind HTTPS.
- **`no-cache`, not `no-store`**, on fixed names: the browser still keeps a copy and revalidates it, so a page that did
  not change loads from the cache after a `304`.
- **Security headers in every location**: nginx drops the server's `add_header` in a location that has its own.
- **`/tmp` as tmpfs** with `read_only`: the unprivileged base writes its PID and temporary files there.
- **Image test on amd64 in Chromium, arm64 by HTTP only**: a browser under QEMU would be slow and adds nothing, the
  content being the same files.
- **The moving tags follow the published releases, not the order of the publications** (2026-12-24, #371): written at
  every publication, `4.9` and `latest` went back to an older version republished by hand. The rule is a small tool
  with its tests rather than lines of shell in the workflow. A beta never counts as newer.
- **`Vary` with `gzip_proxied any`** (2026-12-24, #371): a proxy that keeps answers would otherwise give the compressed
  one to a client that did not ask for it.
- **Caddy stays on its moving tag `caddy:2-alpine` in `compose.https.yaml`** (2026-12-24, #371; pinning it by digest
  like the base image was considered). The base image is rebuilt and republished by this repository when its digest
  moves; the Caddy of the example runs on the self-hoster's machine, where a pinned digest would never move again:
  `docker compose pull` would stop updating the one component that faces the Internet. The same file leaves Kairos
  itself on `latest`, for the same reason.
- **The check drives the canvas through the accessibility elements** (2026-12-24, #371): a click at fixed coordinates
  would break at the first change of layout. Those elements are complete while a dialog is open; once it closes,
  Compose 1.12 leaves them empty, so the check does everything it needs inside the first-task dialog.

### Open questions

None.

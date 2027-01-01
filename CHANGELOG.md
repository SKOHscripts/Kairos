# Changelog

## [4.14.0](https://github.com/SKOHscripts/Kairos/compare/v4.13.0...v4.14.0) (2027-01-01)


### Specs and documentation

* **readme:** put the film below the download buttons [[#404](https://github.com/SKOHscripts/Kairos/issues/404)] ([ee2c668](https://github.com/SKOHscripts/Kairos/commit/ee2c668a03eecd29ca68c58a6c9fd9663bc3bdfd))
* **site:** show Kairos in a film of one minute [[#404](https://github.com/SKOHscripts/Kairos/issues/404)] ([5538924](https://github.com/SKOHscripts/Kairos/commit/5538924e883be612c20855a24bd849f1b9bc5f69))

## [4.13.0](https://github.com/SKOHscripts/Kairos/compare/v4.12.0...v4.13.0) (2026-12-28)


### Bug fixes

* **data:** cut a title that is too long instead of refusing the file ([71f286c](https://github.com/SKOHscripts/Kairos/commit/71f286c6c0e2f07a0adb199b1d8b08d01ef45a2f))
* **data:** refuse a file nested too deep instead of crashing [[#396](https://github.com/SKOHscripts/Kairos/issues/396)] ([63e6cc6](https://github.com/SKOHscripts/Kairos/commit/63e6cc606b132acdf5eadc5e8cc1ad24861eda03))
* **desktop:** Store and portable copies make an old .msi harmless [[#395](https://github.com/SKOHscripts/Kairos/issues/395)] ([cd9cf4c](https://github.com/SKOHscripts/Kairos/commit/cd9cf4ce81842e54b802f99eeeb48cb721a3ebea))
* **team:** refuse a packet older than the last one received [[#397](https://github.com/SKOHscripts/Kairos/issues/397)] ([cf51f76](https://github.com/SKOHscripts/Kairos/commit/cf51f762863031c1d1e3d3f62769eab0e7289e51))
* **web:** never overwrite a linked file that cannot be read [[#396](https://github.com/SKOHscripts/Kairos/issues/396)] ([b87e410](https://github.com/SKOHscripts/Kairos/commit/b87e410b54306853ad2f5e8c5b700366fea93520))


### Specs and documentation

* **spec:** rewrite the team exchanges spec in the common format [[#397](https://github.com/SKOHscripts/Kairos/issues/397)] ([38e2a1a](https://github.com/SKOHscripts/Kairos/commit/38e2a1a109a670645a2508884e645597af776b66))
* **spec:** say where the Store asks why a capability is needed [[#395](https://github.com/SKOHscripts/Kairos/issues/395)] ([f4783f4](https://github.com/SKOHscripts/Kairos/commit/f4783f40d2276dabbabf5c3cef99009df879e4a6))

## [4.12.0](https://github.com/SKOHscripts/Kairos/compare/v4.11.0...v4.12.0) (2026-12-27)


### Features

* **ui:** soften the text of the Cadran style, the ink of the suite [[#389](https://github.com/SKOHscripts/Kairos/issues/389)] ([4bc6239](https://github.com/SKOHscripts/Kairos/commit/4bc6239dd86ee86275b17c59daaa9eb88e81082d))


### Bug fixes

* **desktop:** keep the data when the .msi is updated or removed [[#395](https://github.com/SKOHscripts/Kairos/issues/395)] ([2711134](https://github.com/SKOHscripts/Kairos/commit/271113487c5d559c172ddf84a2cd0c4c2e103181))


### Specs and documentation

* **site:** say where the data is and how to update on Windows [[#395](https://github.com/SKOHscripts/Kairos/issues/395)] ([e90f829](https://github.com/SKOHscripts/Kairos/commit/e90f829b9fe5e9b94bb8f76c18ef3e270297fe5a))


### CI

* **release:** run the workflows on actions that use Node.js 24 [[#388](https://github.com/SKOHscripts/Kairos/issues/388)] ([f1fe374](https://github.com/SKOHscripts/Kairos/commit/f1fe374cdf4b7f199179e426157ca6cd8606be4f))

## [4.11.0](https://github.com/SKOHscripts/Kairos/compare/v4.10.0...v4.11.0) (2026-12-24)


### Features

* CalDAV tasks (inbox and publication), softer black for Cadran, web follow-ups ([7af301f](https://github.com/SKOHscripts/Kairos/commit/7af301fe05d7b6d0c1182bef31a3d3092aa57511))
* **connections:** publish your tasks to a CalDAV list [[#325](https://github.com/SKOHscripts/Kairos/issues/325)] ([59caa83](https://github.com/SKOHscripts/Kairos/commit/59caa838c8c5758926f7bcc6af8dadfe42676193))
* **connections:** read and store the tasks of a CalDAV inbox [[#325](https://github.com/SKOHscripts/Kairos/issues/325)] ([22c9e00](https://github.com/SKOHscripts/Kairos/commit/22c9e000e235ceca50e5808496eaf0caf4c75452))
* **connections:** receive tasks from a CalDAV task inbox [[#325](https://github.com/SKOHscripts/Kairos/issues/325)] ([e4cfe92](https://github.com/SKOHscripts/Kairos/commit/e4cfe920f78059dbaf44d23f6e6d817297c1ae2f))
* **connections:** send the tasks of a mirror to its CalDAV list [[#325](https://github.com/SKOHscripts/Kairos/issues/325)] ([4f6465b](https://github.com/SKOHscripts/Kairos/commit/4f6465b790295e1616a00d92b52720ce61182d88))
* **connections:** write and plan the tasks of a CalDAV mirror [[#325](https://github.com/SKOHscripts/Kairos/issues/325)] ([f193833](https://github.com/SKOHscripts/Kairos/commit/f193833c89a5c946c4dc5005eb258dfc67f7422b))
* **ui:** soften the black of the Cadran style in dark [[#379](https://github.com/SKOHscripts/Kairos/issues/379)] ([81e55d0](https://github.com/SKOHscripts/Kairos/commit/81e55d0a7e30f0332ac832dc893d2c34408b9960))


### Bug fixes

* **release:** fail when the published image cannot be read [[#371](https://github.com/SKOHscripts/Kairos/issues/371)] ([2e22c72](https://github.com/SKOHscripts/Kairos/commit/2e22c729a2a5d5b5a5e0cdf596572154c54d1b09))
* **release:** keep the moving image tags on the latest version [[#371](https://github.com/SKOHscripts/Kairos/issues/371)] ([936e626](https://github.com/SKOHscripts/Kairos/commit/936e626faa09e38b66f00a959fe0edc539c16998))
* **web:** compress the Wasm modules behind a reverse proxy [[#371](https://github.com/SKOHscripts/Kairos/issues/371)] ([bef92ad](https://github.com/SKOHscripts/Kairos/commit/bef92ad5727aaa31baaa01bac7fb83d018b98dfb))
* **web:** say when a private window keeps nothing [[#371](https://github.com/SKOHscripts/Kairos/issues/371)] ([d44f3fc](https://github.com/SKOHscripts/Kairos/commit/d44f3fccb4996d4375e7f64e33a74c2b3c28d0a5))


### Specs and documentation

* **roadmap:** plan the emoji font on demand with Compose 1.13 [[#384](https://github.com/SKOHscripts/Kairos/issues/384)] ([9e2d732](https://github.com/SKOHscripts/Kairos/commit/9e2d732e4555069bb582796bcf14911017f19244))
* **spec:** put the CalDAV tasks spec in the common format [[#325](https://github.com/SKOHscripts/Kairos/issues/325)] ([2ec619e](https://github.com/SKOHscripts/Kairos/commit/2ec619efc6671ace7046836359dea9f24923983e))
* **spec:** record the trial of the task inbox against Radicale [[#325](https://github.com/SKOHscripts/Kairos/issues/325)] ([7fdca05](https://github.com/SKOHscripts/Kairos/commit/7fdca055732b1c42b0ca6682ac83c9a373f7ba41))
* **spec:** record why Caddy keeps its moving tag [[#371](https://github.com/SKOHscripts/Kairos/issues/371)] ([fc22120](https://github.com/SKOHscripts/Kairos/commit/fc22120f60329e83a833f5c139eb9a277a7ecbf1))
* **spec:** settle the open questions of the CalDAV task mirror [[#325](https://github.com/SKOHscripts/Kairos/issues/325)] ([9917e44](https://github.com/SKOHscripts/Kairos/commit/9917e44c7f1397045a0fc235af79dba8dc50f8a8))
* **store:** write the 4.11.0 release notes [[#325](https://github.com/SKOHscripts/Kairos/issues/325)] ([a733f3b](https://github.com/SKOHscripts/Kairos/commit/a733f3b74aa79b75d0de2a9130c48090972a1d1e))
* **store:** write the 4.11.0 release notes [[#325](https://github.com/SKOHscripts/Kairos/issues/325)] ([5d08466](https://github.com/SKOHscripts/Kairos/commit/5d08466a1928d6cd3828fc6185374f2ba12da181))


### CI

* **release:** check the architecture of each image [[#371](https://github.com/SKOHscripts/Kairos/issues/371)] ([0a1ea29](https://github.com/SKOHscripts/Kairos/commit/0a1ea29247f349aa60b50d0e27c77ad7a903eacc))
* **web:** check fonts and storage in Chromium on each web change [[#371](https://github.com/SKOHscripts/Kairos/issues/371)] ([6fe81ec](https://github.com/SKOHscripts/Kairos/commit/6fe81ec39e3ef801a473414ffab0f09af2875297))

## [4.10.0](https://github.com/SKOHscripts/Kairos/compare/v4.9.0...v4.10.0) (2026-12-23)


### Features

* **notes:** bring an archived note back to the waiting notes [[#376](https://github.com/SKOHscripts/Kairos/issues/376)] ([0375888](https://github.com/SKOHscripts/Kairos/commit/0375888b88021069d2899fa8d131c3ac9af06645))
* **site:** put the site on the suite theme: its colours, header, buttons, cards and tables, in light and dark [[#316](https://github.com/SKOHscripts/Kairos/issues/316)] ([9617a90](https://github.com/SKOHscripts/Kairos/commit/9617a90dd45172868a59636e5cc891356bc46a15))
* **store:** show Cadran, the style of a new installation, on the store captures [[#316](https://github.com/SKOHscripts/Kairos/issues/316)] ([0be5d49](https://github.com/SKOHscripts/Kairos/commit/0be5d495d4da378a674e2ee5c5baf945f98a68ec))
* **theme:** start a new installation in Cadran, the style of the suite [[#316](https://github.com/SKOHscripts/Kairos/issues/316)] ([0be5d49](https://github.com/SKOHscripts/Kairos/commit/0be5d495d4da378a674e2ee5c5baf945f98a68ec))


### Specs and documentation

* **roadmap:** give every open issue a version, without a backlog ([484c573](https://github.com/SKOHscripts/Kairos/commit/484c573cd82f171f6b6ebdb6b0e435ee00fd7874))
* **spec:** describe a note unarchived while its message is shown [[#376](https://github.com/SKOHscripts/Kairos/issues/376)] ([124e55c](https://github.com/SKOHscripts/Kairos/commit/124e55c75304b5a8d3dd661f5ff03f66e42b1cbc))
* **spec:** mark the closed calendar and font subjects as not planned ([ba5c8df](https://github.com/SKOHscripts/Kairos/commit/ba5c8dfd810310becadf98b9f4455db062691838))
* **store:** write the 4.10.0 release notes [[#378](https://github.com/SKOHscripts/Kairos/issues/378)] ([0be5d49](https://github.com/SKOHscripts/Kairos/commit/0be5d495d4da378a674e2ee5c5baf945f98a68ec))

## [4.9.0](https://github.com/SKOHscripts/Kairos/compare/v4.8.0...v4.9.0) (2026-12-21)


### Features

* **web:** container image of the web version for amd64 and arm64, with Compose files [[#360](https://github.com/SKOHscripts/Kairos/issues/360)] ([5de849e](https://github.com/SKOHscripts/Kairos/commit/5de849ee6bb0311d392453ba9e34fb2dddc294c3))


### Bug fixes

* **release:** publish the container image when the tag was pushed by hand, and keep the write token out of the build and test steps [[#360](https://github.com/SKOHscripts/Kairos/issues/360)] ([3f1caa1](https://github.com/SKOHscripts/Kairos/commit/3f1caa184188781767fdd6ea55de4f152b577538))
* **web:** say that a page served over plain HTTP keeps nothing, instead of the browser's raw storage error [[#360](https://github.com/SKOHscripts/Kairos/issues/360)] ([acc8e16](https://github.com/SKOHscripts/Kairos/commit/acc8e16376ccae9e713f25b9c386c3cbcbe56e5d))
* **web:** stop downloading fallback fonts from Google, and draw the interface symbols with bundled fonts [[#359](https://github.com/SKOHscripts/Kairos/issues/359)] ([b91b307](https://github.com/SKOHscripts/Kairos/commit/b91b3074f0fd5621f020f03d083b2e7ebeb05e83))


### Refactoring

* **holidays:** take public holidays and working days from the shared module of the suite [[#317](https://github.com/SKOHscripts/Kairos/issues/317)] ([ab64594](https://github.com/SKOHscripts/Kairos/commit/ab6459415c408f4b789b5e774658fc2ebad13161))


### Specs and documentation

* **fdroid:** say where the submodules line goes in the F-Droid recipe, before or after the tag [[#317](https://github.com/SKOHscripts/Kairos/issues/317)] ([6fa0646](https://github.com/SKOHscripts/Kairos/commit/6fa0646f9acfbfa3ce5c89dd7ffaf82cdcd62abb))
* **roadmap:** describe the content of 4.9.0 [[#360](https://github.com/SKOHscripts/Kairos/issues/360)] ([272155e](https://github.com/SKOHscripts/Kairos/commit/272155e67c04537611316f29f4b7267ada6fdca4))
* **site:** say on the privacy page that the web version fetched fonts from Google up to 4.8.0 [[#359](https://github.com/SKOHscripts/Kairos/issues/359)] ([586adec](https://github.com/SKOHscripts/Kairos/commit/586adec1522e6dd640c9670a63aaa7b24fc9afbc))
* **site:** say what the web version draws without a font from another site, and which version a self-hosted image serves [[#359](https://github.com/SKOHscripts/Kairos/issues/359)] ([5dfb33a](https://github.com/SKOHscripts/Kairos/commit/5dfb33a4c540afc33bec9f7f92be068bbdd28225))
* **spec:** describe public holidays taken from the shared module of the suite [[#317](https://github.com/SKOHscripts/Kairos/issues/317)] ([e839ec9](https://github.com/SKOHscripts/Kairos/commit/e839ec9d1cc2740313b0fbb09956206fb02c8ed2))
* **spec:** describe the header of the Data card and what a page with no storage still tries [[#360](https://github.com/SKOHscripts/Kairos/issues/360)] ([bf4aac2](https://github.com/SKOHscripts/Kairos/commit/bf4aac2f18e3587dd9e749b68bb63bde7037c3d0))
* **spec:** describe the holiday gate and the F-Droid submodule of 4.9.0 [[#317](https://github.com/SKOHscripts/Kairos/issues/317)] ([8515649](https://github.com/SKOHscripts/Kairos/commit/8515649511ef6ad18a907aed116a8a1583df3cb5))
* **spec:** rewrite the export and import spec in the common format, and say what a page with no browser storage shows [[#360](https://github.com/SKOHscripts/Kairos/issues/360)] ([68a479b](https://github.com/SKOHscripts/Kairos/commit/68a479bea5d5ad8889e0233139fdb2113f82747c))
* **spec:** specify the container image of the web version [[#360](https://github.com/SKOHscripts/Kairos/issues/360)] ([c7e6ec0](https://github.com/SKOHscripts/Kairos/commit/c7e6ec0cce2aa60d2d10ca53f31dd9d5e2fca57f))
* **spec:** specify the fonts of the web version, with no font from another site [[#359](https://github.com/SKOHscripts/Kairos/issues/359)] ([2a0e3d5](https://github.com/SKOHscripts/Kairos/commit/2a0e3d517a4e5db549a399f03983ea22cce8dac7))
* **store:** write the 4.9.0 release notes [[#360](https://github.com/SKOHscripts/Kairos/issues/360)] ([40cd8db](https://github.com/SKOHscripts/Kairos/commit/40cd8dbfb353533570080f23b7cd95a7a6c1e198))


### Build

* **wip:** move the wip pin to 1.6.0, the release that carries the shared build check [[#317](https://github.com/SKOHscripts/Kairos/issues/317)] ([5f2e57c](https://github.com/SKOHscripts/Kairos/commit/5f2e57c5bdca779a2b0af96c9f604640a2d7b100))
* **wip:** move the wip pin to the holiday table of python-holidays 0.111 and the shared build check [[#317](https://github.com/SKOHscripts/Kairos/issues/317)] ([a45729d](https://github.com/SKOHscripts/Kairos/commit/a45729d78d3bd86d32a0979dc0849b2b726b9541))


### CI

* **build:** checks on wip pin bumps, and F-Droid submodule steps [[#317](https://github.com/SKOHscripts/Kairos/issues/317)] ([221dbd9](https://github.com/SKOHscripts/Kairos/commit/221dbd9ce313748f1bd9be46aa30a8d0f76fea5a))
* **build:** run the app and F-Droid checks when only the wip pin moves [[#317](https://github.com/SKOHscripts/Kairos/issues/317)] ([c6e3bb5](https://github.com/SKOHscripts/Kairos/commit/c6e3bb5d13b4aff0f0e34a3b02f6bb1d4cd112a1))
* **release:** build, test in Chromium and publish the container image on GHCR [[#360](https://github.com/SKOHscripts/Kairos/issues/360)] ([4c8fcb8](https://github.com/SKOHscripts/Kairos/commit/4c8fcb82b1643c91168ba38d1d90f2ed80827052))

## [4.8.0](https://github.com/SKOHscripts/Kairos/compare/v4.8.0-beta.1...v4.8.0) (2026-12-18)


### Features

* **site:** publish the specifications site under /Kairos/docs/ [[#314](https://github.com/SKOHscripts/Kairos/issues/314)] ([336e3f0](https://github.com/SKOHscripts/Kairos/commit/336e3f0fa3c77cd97ac38434879866c7e8d712ac))
* **site:** show the suite bar, its search and a dark theme [[#315](https://github.com/SKOHscripts/Kairos/issues/315)] ([8ac9ecc](https://github.com/SKOHscripts/Kairos/commit/8ac9ecc39b932e82e886846b653560d03e2e5b4e))


### Bug fixes

* **timer:** keep the mini window on the active workspace [[#349](https://github.com/SKOHscripts/Kairos/issues/349)] ([4dfe031](https://github.com/SKOHscripts/Kairos/commit/4dfe031d847f88d907ca383efcb02683a2db37ff))
* **ui:** make the Stop timer button readable in the Cadran style [[#348](https://github.com/SKOHscripts/Kairos/issues/348)] ([a5ac1a1](https://github.com/SKOHscripts/Kairos/commit/a5ac1a1362cd39297e3bc9a4ed12f7b7b2f2d422))


### Specs and documentation

* **roadmap:** record what 4.8.0 ships, ready to tag [[#335](https://github.com/SKOHscripts/Kairos/issues/335)] ([2a4fe38](https://github.com/SKOHscripts/Kairos/commit/2a4fe389b0648a16468a9e896df748c9ccfe81f2))
* **spec:** fix the 31 broken citations found by the code map check [[#331](https://github.com/SKOHscripts/Kairos/issues/331)] ([0a73473](https://github.com/SKOHscripts/Kairos/commit/0a7347314939c79f96bf898d12465599efe5f207))
* **spec:** rewrite the Cadran style spec, add the Stop button pair [[#348](https://github.com/SKOHscripts/Kairos/issues/348)] ([6ed4200](https://github.com/SKOHscripts/Kairos/commit/6ed4200fd7618dcb2c5aa949992db45361f5f7fe))
* **spec:** rewrite the timer-in-sight spec in the common format [[#349](https://github.com/SKOHscripts/Kairos/issues/349)] ([239552d](https://github.com/SKOHscripts/Kairos/commit/239552d12819aa470bb9c3c9739cc5c51be3e309))
* **store:** write the 4.8.0 release notes [[#335](https://github.com/SKOHscripts/Kairos/issues/335)] ([81c1230](https://github.com/SKOHscripts/Kairos/commit/81c12307cbd5bc9215c225da613dfc966c77dcb4))


### Build

* **site:** move the wip pin to 1.3.0, declare French, drop the index cut [[#346](https://github.com/SKOHscripts/Kairos/issues/346)] ([00aa911](https://github.com/SKOHscripts/Kairos/commit/00aa911fa0c930ccbf5d4c628e4bf07ea52cc6fb))
* **site:** move the wip pin to 1.4.0, the suite theme on the specifications site [[#351](https://github.com/SKOHscripts/Kairos/issues/351)] ([0e641a6](https://github.com/SKOHscripts/Kairos/commit/0e641a609ac091a49c94ba4266a55501688532a9))


### CI

* **checks:** run the code map check on every pull request [[#331](https://github.com/SKOHscripts/Kairos/issues/331)] ([5058363](https://github.com/SKOHscripts/Kairos/commit/5058363e6474dc8a4d574650a24eb67832f7554b))
* **release:** declare the HERMES versions Kairos works with and gate tags on a wip release [[#329](https://github.com/SKOHscripts/Kairos/issues/329)] ([aa9ffd6](https://github.com/SKOHscripts/Kairos/commit/aa9ffd6fc9e4075b38c24ec84a026b252bfa0a4c))

## [4.8.0-beta.1](https://github.com/SKOHscripts/Kairos/compare/v4.7.0...v4.8.0-beta.1) (2026-12-15)


### Features

* **recurrence:** compute and store custom repeat rules [[#335](https://github.com/SKOHscripts/Kairos/issues/335)] ([19fd0c6](https://github.com/SKOHscripts/Kairos/commit/19fd0c69916309bb1ffef0e572612170901fa494))
* **recurrence:** one Repeat menu for tasks and slots [[#335](https://github.com/SKOHscripts/Kairos/issues/335)] ([291d78c](https://github.com/SKOHscripts/Kairos/commit/291d78c5c867fa8686070da5911b5341f79025b0))
* **recurrence:** repeat tasks and slots with a custom rule [[#335](https://github.com/SKOHscripts/Kairos/issues/335)] ([e91ec34](https://github.com/SKOHscripts/Kairos/commit/e91ec34ea0525c5a522fde4ee89e9a4e5fbe2460))


### Bug fixes

* **recurrence:** word repeat summaries like the menu entries [[#335](https://github.com/SKOHscripts/Kairos/issues/335)] ([9653d1e](https://github.com/SKOHscripts/Kairos/commit/9653d1ef203ba81c348dbb8424197acf632fcedc))


### Refactoring

* **recurrence:** compute every series with one rule engine [[#337](https://github.com/SKOHscripts/Kairos/issues/337)] ([51a606e](https://github.com/SKOHscripts/Kairos/commit/51a606ec3e5a4b1f3023aed07b7ce7c203d9ab0f))


### Specs and documentation

* **roadmap:** plan custom recurrences in 4.8.0, beta first [[#335](https://github.com/SKOHscripts/Kairos/issues/335)] ([ee9172b](https://github.com/SKOHscripts/Kairos/commit/ee9172be66c8a77db1a050a3e976022f7eac6792))
* **roadmap:** ship the single recurrence engine in 4.8.0-beta.1 [[#337](https://github.com/SKOHscripts/Kairos/issues/337)] ([dd18d0b](https://github.com/SKOHscripts/Kairos/commit/dd18d0b00d5b31fc39ef9a64573254a09de5abef))
* **spec:** main carries 4.8.0-beta.1 from the opening of 4.8 [[#335](https://github.com/SKOHscripts/Kairos/issues/335)] ([a246b45](https://github.com/SKOHscripts/Kairos/commit/a246b45d511697e648398150174070007e0ea1dc))
* **spec:** specify one recurrence rule for tasks and slots, every N days, weeks, months or years [[#335](https://github.com/SKOHscripts/Kairos/issues/335)] ([dd63464](https://github.com/SKOHscripts/Kairos/commit/dd634641f5bb2cd6a687dad5ef94d4959f78a1a6))

## [4.7.0](https://github.com/SKOHscripts/Kairos/compare/v4.7.0-beta.1...v4.7.0) (2026-12-14)


### Specs and documentation

* **claude:** adopt the suite rules and shared skills of wip [[#312](https://github.com/SKOHscripts/Kairos/issues/312)] ([bf74a3d](https://github.com/SKOHscripts/Kairos/commit/bf74a3dbaa9f9dcbbb1d3534829d0df5da4520a7))
* **roadmap:** list the common issue types of the suite [[#312](https://github.com/SKOHscripts/Kairos/issues/312)] ([29364d6](https://github.com/SKOHscripts/Kairos/commit/29364d656e37ffe6f202df234609690dac3353db))


### CI

* **codemap:** use the code map generator of wip [[#313](https://github.com/SKOHscripts/Kairos/issues/313)] ([6c69177](https://github.com/SKOHscripts/Kairos/commit/6c691778ef1a849d175eaa18bc0693d249e8dbda))
* **labels:** apply the common labels of the suite every week [[#312](https://github.com/SKOHscripts/Kairos/issues/312)] ([9ded7bb](https://github.com/SKOHscripts/Kairos/commit/9ded7bbf3452ac2b3401bc25b9a745026ec54f61))
* **templates:** adopt the suite issue forms and PR template [[#312](https://github.com/SKOHscripts/Kairos/issues/312)] ([f039b0e](https://github.com/SKOHscripts/Kairos/commit/f039b0ebae52b27b25609bfd848f14b3cd845c72))

## [4.7.0-beta.1](https://github.com/SKOHscripts/Kairos/compare/v4.6.1...v4.7.0-beta.1) (2026-12-14)


### Features

* **android:** add Interrupted to the timer notification [[#324](https://github.com/SKOHscripts/Kairos/issues/324)] ([26712bf](https://github.com/SKOHscripts/Kairos/commit/26712bf6b376e21e1b179b1b9bf702d8476446ee))
* **recap:** add a Period mode over the last 7 or 30 days or a range ([9376b41](https://github.com/SKOHscripts/Kairos/commit/9376b4193ea729277b28a5624c51b64c163b4f2f))
* **site:** add Features, Install, Machine learning and Settings pages [[#321](https://github.com/SKOHscripts/Kairos/issues/321)] ([38369ff](https://github.com/SKOHscripts/Kairos/commit/38369fff71cb17cf52ce5edc06a3ed051ebbc8a6))
* **site:** add a Roadmap page built from the version milestones [[#321](https://github.com/SKOHscripts/Kairos/issues/321)] ([7aad07e](https://github.com/SKOHscripts/Kairos/commit/7aad07e0cc5f2d6468325fb637ff86569f760980))
* **site:** publish the user pages and add them to the site menu [[#321](https://github.com/SKOHscripts/Kairos/issues/321)] ([16ec261](https://github.com/SKOHscripts/Kairos/commit/16ec26129785002f18c3a46b14a11738430920e2))
* **timer:** add a resume note written from the Now card or the mini window ([9760e1e](https://github.com/SKOHscripts/Kairos/commit/9760e1e52bddd4a23ce9ddb6481fd57f06ff7059))
* **timer:** count continuous work across tasks and ring the break at the task end ([929f343](https://github.com/SKOHscripts/Kairos/commit/929f3436b0cc962ab47d3256f4bbebdebd6039d3))
* **timer:** show the running timer in a mini window on desktop [[#324](https://github.com/SKOHscripts/Kairos/issues/324)] ([4dc26cd](https://github.com/SKOHscripts/Kairos/commit/4dc26cd2c655ff5ed3dd18b6fc022a1cab094179))
* **timer:** show the scientific sources behind the pomodoro breaks ([49ef524](https://github.com/SKOHscripts/Kairos/commit/49ef5240961ae411c08e143425f655c7f4d9daae))


### Bug fixes

* **guide:** list the resume note and the Android Interrupted action on the mini window card ([a66da6e](https://github.com/SKOHscripts/Kairos/commit/a66da6e23a47c4307d6cfcbdb7f345a94cf6289f))
* **settings:** explain what the pomodoro setting does [[#324](https://github.com/SKOHscripts/Kairos/issues/324)] ([7e07526](https://github.com/SKOHscripts/Kairos/commit/7e0752661a4d6908a3fd4e7b821e75415a7d8862))


### Specs and documentation

* **claude:** document user content on the site first [[#321](https://github.com/SKOHscripts/Kairos/issues/321)] ([bf262fe](https://github.com/SKOHscripts/Kairos/commit/bf262feaf4cf8600ce20db73274b9ea35846c901))
* **readme:** link each user section to its page on the site [[#321](https://github.com/SKOHscripts/Kairos/issues/321)] ([c13c107](https://github.com/SKOHscripts/Kairos/commit/c13c10745f030b7043c7ae8b29449fb8add32487))
* **roadmap:** plan CalDAV tasks in 4.11.0 [[#325](https://github.com/SKOHscripts/Kairos/issues/325)] ([4b81bb4](https://github.com/SKOHscripts/Kairos/commit/4b81bb44731c4e017674a588ea561696858d0023))
* **roadmap:** plan the [wip] suite issues in 4.7.0 to 4.10.0 [[#312](https://github.com/SKOHscripts/Kairos/issues/312)] ([05cf906](https://github.com/SKOHscripts/Kairos/commit/05cf906d470878986b35f9e51e2d975ebc208cc1))
* **roadmap:** plan the visible timer in 4.7.0 [[#324](https://github.com/SKOHscripts/Kairos/issues/324)] ([9ce02da](https://github.com/SKOHscripts/Kairos/commit/9ce02dab776cee259dd2545a1cc5419a7344c08a))
* **roadmap:** ship 4.7.0 as a beta first, [#312](https://github.com/SKOHscripts/Kairos/issues/312) and [#313](https://github.com/SKOHscripts/Kairos/issues/313) during the betas [[#324](https://github.com/SKOHscripts/Kairos/issues/324)] ([e9ae64f](https://github.com/SKOHscripts/Kairos/commit/e9ae64f07b7603f08ac85df3ca95846d3d654379))
* **spec:** specify CalDAV tasks with one writer per list, inbox then mirror [[#325](https://github.com/SKOHscripts/Kairos/issues/325)] ([0112390](https://github.com/SKOHscripts/Kairos/commit/011239088b93f9d752e7c383915855c17ee03b38))
* **spec:** specify evidence-based pomodoro breaks and the resume note ([cad99e0](https://github.com/SKOHscripts/Kairos/commit/cad99e0546434b344fb2fab7c603ec3a6f225162))
* **spec:** specify the recap over the last 7 or 30 days or a chosen range ([91a1329](https://github.com/SKOHscripts/Kairos/commit/91a132987dccc9256293e712f96321c5638017db))
* **spec:** specify the timer mini window and Interrupted in the timer notification [[#324](https://github.com/SKOHscripts/Kairos/issues/324)] ([1c79e68](https://github.com/SKOHscripts/Kairos/commit/1c79e68349391ef5940073b7809679dbf43ed836))
* **spec:** specify the user site in French and English [[#321](https://github.com/SKOHscripts/Kairos/issues/321)] ([48c8cf9](https://github.com/SKOHscripts/Kairos/commit/48c8cf9883524a68fd21303a0bd15be066b7e437))
* **spec:** trace the evidence-based pomodoro breaks as implemented ([051b3b7](https://github.com/SKOHscripts/Kairos/commit/051b3b761ac7e7d060b854dd5893e119f73b15b4))
* **spec:** trace the user site and move the feature list rule to it [[#321](https://github.com/SKOHscripts/Kairos/issues/321)] ([a648ff8](https://github.com/SKOHscripts/Kairos/commit/a648ff88608f2e9a34080cf50287c4eb9d835a93))
* **store:** show the period recap and the pomodoro sources in the screenshots ([54965fe](https://github.com/SKOHscripts/Kairos/commit/54965fe29b61cb9d7b4143393e0c3d4aedaff5ec))
* **store:** write the 4.7.0 release notes and describe the breaks and the mini window ([c971a96](https://github.com/SKOHscripts/Kairos/commit/c971a96c9da65370dadee4f22901faf70f3294b0))

## [4.6.1](https://github.com/SKOHscripts/Kairos/compare/v4.6.0...v4.6.1) (2026-12-03)


### Bug fixes

* **ci:** pass the .msix itself to msstore publish so the Store submission runs [[#215](https://github.com/SKOHscripts/Kairos/issues/215)] ([b287569](https://github.com/SKOHscripts/Kairos/commit/b28756915de1e88e2e307dda2a363464393cdbfb))

## [4.6.0](https://github.com/SKOHscripts/Kairos/compare/v4.6.0-beta.3...v4.6.0) (2026-12-02)


### Specs and documentation

* **site:** offer Kairos from the Microsoft Store on the download pages and README [[#215](https://github.com/SKOHscripts/Kairos/issues/215)] ([dfd1633](https://github.com/SKOHscripts/Kairos/commit/dfd1633a1a40c69ee273b0accc264c174eccf875))
* **spec:** record how the Microsoft Store API keys were set up and how to renew them [[#215](https://github.com/SKOHscripts/Kairos/issues/215)] ([ef10117](https://github.com/SKOHscripts/Kairos/commit/ef101179cbad1fdb9cc365ab96359fcdb45d3d50))


### Build

* **release:** align release-please with version 4.6.0-beta.3 ([d92266e](https://github.com/SKOHscripts/Kairos/commit/d92266eac67c3875c1bce029586a7b0ca20f038b))


### CI

* **release:** check the Microsoft Store keys on manual test builds [[#215](https://github.com/SKOHscripts/Kairos/issues/215)] ([dffac97](https://github.com/SKOHscripts/Kairos/commit/dffac97118d2676364887b3cf165a872e4cdb035))
* **release:** submit final versions to the Microsoft Store and drop SignPath signing [[#215](https://github.com/SKOHscripts/Kairos/issues/215)] ([b10bdc0](https://github.com/SKOHscripts/Kairos/commit/b10bdc02f80e9e45c8b00ca9484bf33f8f893f94))

## [4.6.0-beta.3](https://github.com/SKOHscripts/Kairos/compare/v4.6.0-beta.2...v4.6.0-beta.3) (2026-11-30)


### Features

* **android:** record a voice note in one tap from a Quick Settings tile [[#299](https://github.com/SKOHscripts/Kairos/issues/299)] ([2c97046](https://github.com/SKOHscripts/Kairos/commit/2c970469f5db41b2d76d02c5256f765bff454606))
* **notes:** keep voice notes with their note in the export and the linked file [[#299](https://github.com/SKOHscripts/Kairos/issues/299)] ([629dfc3](https://github.com/SKOHscripts/Kairos/commit/629dfc3591c12450659cd92cc23b2182d3feb5b0))
* **notes:** record and play voice notes in Notes [[#299](https://github.com/SKOHscripts/Kairos/issues/299)] ([5a22192](https://github.com/SKOHscripts/Kairos/commit/5a221928e05346ff6d6fd29a891c40507ce6a287))


### Bug fixes

* **android:** read the voice note message through ui so the panel compiles [[#299](https://github.com/SKOHscripts/Kairos/issues/299)] ([8d8c548](https://github.com/SKOHscripts/Kairos/commit/8d8c548c985bb265c9edca4025bbb4926f0664ce))


### Specs and documentation

* **spec:** drop the example app from the voice notes spec [[#299](https://github.com/SKOHscripts/Kairos/issues/299)] ([101275b](https://github.com/SKOHscripts/Kairos/commit/101275bce7d2eea8615d30d98b0f97c773efa2d1))
* **spec:** specify voice notes with a Quick Settings tile [[#299](https://github.com/SKOHscripts/Kairos/issues/299)] ([c0c9a96](https://github.com/SKOHscripts/Kairos/commit/c0c9a96730f407ffe302d91bf86d97e7ef2fecbe))
* **spec:** trace voice notes across the specs [[#299](https://github.com/SKOHscripts/Kairos/issues/299)] ([d32966a](https://github.com/SKOHscripts/Kairos/commit/d32966a8ac456e2f5db17c7b896f331c0e6f8da0))


### Build

* **audio:** add an Opus codec module for voice notes [[#299](https://github.com/SKOHscripts/Kairos/issues/299)] ([81225e8](https://github.com/SKOHscripts/Kairos/commit/81225e8ee54b9aade3277fbe3ae5f8df0c0c98c0))

## [4.6.0-beta.2](https://github.com/SKOHscripts/Kairos/compare/v4.6.0-beta.1...v4.6.0-beta.2) (2026-11-28)


### Features

* **notes:** add, paste, view and share images in notes [[#295](https://github.com/SKOHscripts/Kairos/issues/295)] ([c75641b](https://github.com/SKOHscripts/Kairos/commit/c75641b38df0f08e9dec1b54cc2041819104f5a2))
* **notes:** share text or a link to Kairos on Android to create a note [[#293](https://github.com/SKOHscripts/Kairos/issues/293)] ([b69246a](https://github.com/SKOHscripts/Kairos/commit/b69246a0a86cda3649e1331b5a29553a69669c0f))
* **notes:** store, export and sync note images [[#295](https://github.com/SKOHscripts/Kairos/issues/295)] ([9038897](https://github.com/SKOHscripts/Kairos/commit/9038897bff778b3d05fc38716e1d1510b463fd39))
* **store:** render desktop screenshots for the Microsoft Store [[#215](https://github.com/SKOHscripts/Kairos/issues/215)] ([e1c062d](https://github.com/SKOHscripts/Kairos/commit/e1c062df3da8d7120c5556f10bf1189d134da1b3))


### Bug fixes

* **store:** keep every logo scale in a single resources.pri [[#215](https://github.com/SKOHscripts/Kairos/issues/215)] ([024290f](https://github.com/SKOHscripts/Kairos/commit/024290fc89822b13c0aa2793c4054ac4b0125dec))


### Specs and documentation

* **claude:** pull request layout and changelog-ready commit subjects [[#296](https://github.com/SKOHscripts/Kairos/issues/296)] ([4cc5d84](https://github.com/SKOHscripts/Kairos/commit/4cc5d84999804006bbea428588748c4c82887ff9))
* **roadmap:** images in notes in 4.6.0-beta.2 [[#295](https://github.com/SKOHscripts/Kairos/issues/295)] ([d2d5abd](https://github.com/SKOHscripts/Kairos/commit/d2d5abd31f8a8f00836dab306a4a8e367a430bd5))
* **site:** add an English privacy policy page for the Microsoft Store [[#215](https://github.com/SKOHscripts/Kairos/issues/215)] ([28f9cf9](https://github.com/SKOHscripts/Kairos/commit/28f9cf98cc06e945cea53ed405c0c3b141085ad5))
* **site:** mention the desktop update check among network uses [[#215](https://github.com/SKOHscripts/Kairos/issues/215)] ([83cfa7d](https://github.com/SKOHscripts/Kairos/commit/83cfa7da0583115ef282cb08debe18ec4ecff850))
* **spec:** clipboard images on every platform, images in 4.6.0-beta.2 [[#295](https://github.com/SKOHscripts/Kairos/issues/295)] ([71eedf1](https://github.com/SKOHscripts/Kairos/commit/71eedf17b078702d5b2f7c437461a3e40039d3de))
* **spec:** desktop screenshots for the Microsoft Store listing [[#215](https://github.com/SKOHscripts/Kairos/issues/215)] ([b598c51](https://github.com/SKOHscripts/Kairos/commit/b598c513d5616a335d309a4d583166b97b0cf54e))
* **spec:** images in notes [[#295](https://github.com/SKOHscripts/Kairos/issues/295)] ([09a3cd2](https://github.com/SKOHscripts/Kairos/commit/09a3cd225fbf18ca38f2f8863eb7e31b2bea5854))
* **spec:** images in notes implemented, impacts carried over [[#295](https://github.com/SKOHscripts/Kairos/issues/295)] ([b9279a3](https://github.com/SKOHscripts/Kairos/commit/b9279a3fcf88410a0def4e07b15dec0ee4bcaf0b))
* **spec:** Microsoft Store MSIX package as Kairos Planner [[#215](https://github.com/SKOHscripts/Kairos/issues/215)] ([3c5a847](https://github.com/SKOHscripts/Kairos/commit/3c5a8474bdd813d009142dada28f95bec402baf4))
* **spec:** Release Please keeps the release pull request and CHANGELOG.md [[#296](https://github.com/SKOHscripts/Kairos/issues/296)] ([13955ea](https://github.com/SKOHscripts/Kairos/commit/13955ea63d80fe70ea2ff8fbd379b2cab60f06f4))
* **spec:** share to Kairos on Android creates a note [[#293](https://github.com/SKOHscripts/Kairos/issues/293)] ([045fd83](https://github.com/SKOHscripts/Kairos/commit/045fd83139667a2e220b0a66db528bbc044d9ded))
* **store:** desktop screenshots of the Microsoft Store listing [[#215](https://github.com/SKOHscripts/Kairos/issues/215)] ([4ad06d5](https://github.com/SKOHscripts/Kairos/commit/4ad06d59f7a3cb3bbf9f462803b615ebe2eb2f28))
* **store:** Notes screenshot with the add-image button [[#295](https://github.com/SKOHscripts/Kairos/issues/295)] ([d3a888e](https://github.com/SKOHscripts/Kairos/commit/d3a888eda29be1df6cfa3fe1a6b448417ae93738))


### Build

* **store:** build the MSIX package of the Microsoft Store [[#215](https://github.com/SKOHscripts/Kairos/issues/215)] ([33c523f](https://github.com/SKOHscripts/Kairos/commit/33c523fd116bd9bf473ca861cfd30ed09c04fbd0))


### CI

* **release:** release pull request and changelog by Release Please [[#296](https://github.com/SKOHscripts/Kairos/issues/296)] ([e34ee1f](https://github.com/SKOHscripts/Kairos/commit/e34ee1f7aee7a7c97f267cf949b4d0f6bd24ad90))
* **release:** release-as 4.6.0-beta.2, the version of main [[#296](https://github.com/SKOHscripts/Kairos/issues/296)] ([3ecf6f2](https://github.com/SKOHscripts/Kairos/commit/3ecf6f29b1448744d263b07824c7df172c800bd4))

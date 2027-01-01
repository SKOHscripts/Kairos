# The film

_Role: the film of one minute that shows what Kairos does to whoever finds it on its site, on GitHub or in a store: what
it shows, its music, how it is made again from the application, and where it is shown. Files covered:
`kmp/tools/film/film.mjs`, `kmp/tools/film/stage.js`, `kmp/tools/film/script.json`, `kmp/tools/film/MUSIC.md`,
`kmp/tools/film/morning-coffee.mp3`, `site/film.mp4`, `site/film.jpg`, `site/film-play.jpg`,
`fastlane/metadata/android/en-US/video.txt`, the film's part of the six home pages (`site/index.html`,
`site/en/index.html`, `site/es/index.html`, `site/de/index.html`, `site/ru/index.html`, `site/it/index.html`) and of
`site/style.css`, the picture of `README.md` and `README.fr.md`. Tests: `kmp/tools/test_film.py`,
`kmp/desktopApp/src/jvmTest/kotlin/com/skohscripts/kairos/desktop/FilmUiTest.kt`._

Status: implemented on 2026-12-31, on the film that the owner approved that day. Ticket: #404.

## 1. Business need

### Problem and goal

Whoever finds Kairos on its site, on GitHub or in a store sees screenshots and text. What makes it different is a
movement, which no picture shows: a list that sorts itself, a day that rebuilds itself when a call arrives. The film
shows it in one minute, with the screens of Kairos themselves, and a person makes it again with one command when these
screens change.

### Users and roles

- **Visitor**: watches the film, often without sound, on a computer or a phone.
- **Owner**: makes it again, looks at it, publishes it, and uploads it to the Microsoft Store.

### Requirements

- **R1.** The film lasts 60 s at most, the length that the Microsoft Store recommends, in 1920 × 1080 at 30 images a
  second. It is an MP4 file that browsers play (H.264 with 4:2:0 colours, AAC sound), whose playing starts before its
  end is loaded, of 9 MB at most. It is in English.
- **R2.** It tells one day, in nine parts, in this order. Each one has its sentence, and shows what the sentence says.

  | From | Sentence | What is shown |
  |---|---|---|
  | 0 s | "47 tasks. Not one says “start with me”." | the titles of the 47 open tasks, which go by |
  | 5.6 s | "Kairos does. It sorts your tasks, and tells you what to do now." | the Day view; its card "Up next" comes out of the phone, and the task is underlined |
  | 12.0 s | "It fits them around your meetings." | the day from 9:00 to 18:00; the seven tasks take their places around lunch and a meeting |
  | 19.1 s | "You plan 45 minutes." | the report to write, alone in full colour |
  | 22.9 s | "Machine learning says 1 h 30." | its block grows; the estimate of its task sheet and the three tasks most like it |
  | 30.4 s | "A call at 10? Your day moves by itself." | the call arrives, the tasks move after it; the card "Your day" says "It fits before 18:00." |
  | 39.5 s | "6 pm. All done for today." | the Day view in the evening, in the dark theme: "Done today: 7", then "Nothing to do for now." |
  | 45.2 s | "No account. No ads. No tracking. Your data stays on your device." | the dial of Kairos, large |
  | 50.8 s | "Kairos The right time for every task. Free and open source. Android, Windows, Linux, macOS and the web. skohscripts.github.io/Kairos" | the logo, and "Filmed in Kairos, on an invented day" |

- **R3.** The film is understood without sound: everything it says is written, and each part lasts long enough for its
  sentence, at 17 characters a second. On the image of 1920 px, a sentence is 44 px high at least, and the application
  is drawn at 1.8 px per dp at least.
- **R4.** Every screen is drawn by the application, on an invented day: the film enlarges, moves, dims and underlines
  them, and changes no word and no figure. Between two plans of the day, it slides each block from its place in the
  first to its place in the second, where the application changes at once; both plans are those that Kairos makes.
- **R5.** The automated tests of the application fail when it no longer shows a text that the film shows, or no longer
  gives the report the durations that the film says (45 min planned, 1 h 30 learned), with 47 open tasks and 7 today.
- **R6.** One command makes the film, in under 3 minutes on 4 cores, whatever the day. Made again from the same screens,
  it is the same file. When something is missing or a screen no longer shows its text, the command says what, and leaves
  the former film.
- **R7.** The music is "Morning Coffee" by HoliznaCC0, under CC0 1.0 (approved by the owner on 2026-12-31). The parts
  change on its beats, or close to them. It fades out over the last 2.6 s. The repository keeps the file used, its
  address, its licence, the day it was read, and its checksum.
- **R8.** Each of the six home pages of the site shows the film under its download buttons: a picture of 200 kB at most
  until the person presses play, then the controls of the browser. Nothing plays by itself, and a phone plays it in its
  place. Under it, in the language of the page, a line says how long it is, that it has no voice and, on the five other
  pages, that it is in English; a folded panel gives what its nine parts say and show.
- **R9.** The two README files show that picture below their logo, their badges, their introduction and the download
  buttons, and above their first section, with the sign of a player. It leads to the film on the home page of their
  language, since a README shows no video that it holds.
- **R10.** The F-Droid listing gives the address of the film on the site.
- **R11.** On request, the command also writes the three files that the Microsoft Store takes, which the owner uploads:
  the film in the format that it asks for, its thumbnail, and the image at the top of the listing, without any text or
  any screen of the application.

### Business rules and data

- A bar lasts 2.824 s (85 beats a minute). The times of R2 are bars 0, 2, 4.25, 6.75, 8.1, 10.75, 14, 16 and 18, and the
  film ends at bar 20.75 (58.6 s).
- The film starts at bar 2 of the music and skips its bars 12 to 15. Its calm bars fall on the evening, and its return
  on the logo.
- The invented day is Tuesday 12 January 2027: 7 tasks for the day, 40 planned later, lunch from 12:00 to 13:00, a
  meeting from 15:00 to 16:00, and 17 finished tasks, timed, that the model learned from.
- The dial in the corner fills with the hours of the day, and becomes the logo at the end.
- The picture of R8 and R9 is the image of the film at 38.5 s: the day rebuilt around the call.

### Errors and edge cases

- The music is absent, or its checksum differs: the command says so before it draws anything.
- The submodule `wip`, `ffmpeg` or a browser is missing: the command names it. Without a browser it exits with 2.
- A screen lacks a text of the film: the test of R5 names the screen and the text, and the command stops.
- The film is over 9 MB, or a picture over 200 kB: the command says which, and its size.
- The command gets another argument than `--store <folder>`: it says how to use it, and exits with 2.

### Non-functional requirements

- **Privacy**: invented data only. The file carries no date, no name and no address of the machine that made it. The
  page loads the film from the site itself, and from nowhere else.
- **Accessibility**: the panel under the film says what it shows, for whoever does not see it or does not read English;
  nothing flashes; the film is reached and played from the keyboard, by the controls of the browser.
- **Weight of the site**: a home page loads the picture, and not the film until the person presses play.

### Success criteria

- R1: the film of the site has the length, the image rate, the weight, the image size and the formats that R1 says, and
  its index comes before its images, read in the file itself (`kmp/tools/test_film.py::FilmTest.test_film`).
- R2: the sentences of the script and their times are those of the table of R2
  (`kmp/tools/test_film.py::FilmTest.test_script_says_what_the_spec_says`).
- R3: each part lasts long enough for its sentence (`kmp/tools/test_film.py::FilmTest.test_each_part_can_be_read`); the
  sizes, by reading `kmp/tools/film/stage.js`.
- R4, R5: the application shows each text of the film, on 47 open tasks, 7 of them today, and gives the report its two
  durations (`FilmUiTest.kt::theAppShowsWhatTheFilmSays`); the command takes every view that this test draws
  (`kmp/tools/test_film.py::FilmTest.test_the_command_looks_for_the_views_that_are_drawn`).
- R6: two makings gave the same file, to the byte: measured by hand, in the pull request. Without the music, or on a
  wrong use, the command says so (`kmp/tools/test_film.py::FilmTest.test_makes_nothing_without_its_music`).
- R7: the music has the checksum that `MUSIC.md` writes (`kmp/tools/test_film.py::FilmTest.test_music`).
- R8: the six pages show the film, and the English one gives its very sentences
  (`kmp/tools/test_film.py::FilmTest.test_home_pages_show_the_film`).
- R9: `kmp/tools/test_film.py::FilmTest.test_readmes_show_the_film_under_the_buttons`.
- R10: `kmp/tools/test_film.py::FilmTest.test_fdroid_listing_gives_the_address_of_the_film`.
- R11: the formats of the three files, compared by hand with the page of Microsoft (§ Decisions).

### Out of scope / deferred

- **The film in the other languages**: one film, in English, as for HERMES (owner, 2026-12-31). The pages translate its
  sentences.
- **Habits**: a habit settles over months, and the film tells one day.
- **The Team space, notes, statistics**: one minute holds one idea.
- **A film made by CI at each release**: see Decisions.

## 2. Technical solution

### Design

`script.json` says what the film says and when, in bars of the music. `film.mjs` works in three steps:

1. **Take**: it runs `FilmUiTest`, which draws the Day view of a phone (412 dp wide, without a window) on the invented
   day, at a frozen hour, in six states: the day without a task, planned, learned, with the call, the sheet of the
   report, and the evening. With `FILM_OUT`, the test writes the picture of each one at 3 px per dp, the place of the
   texts that the film shows, line by line for those it underlines, and the plan of the day. Without it, as in CI, the
   test only checks these texts and durations.
2. **Draw**: `stage.js` draws the image of a given second on a canvas, from these pictures and places. Nothing in it
   reads the clock, so each core draws its share of the 1,758 images in any order.
3. **Encode**: `ffmpeg` joins the images and the music.

The sentences are in Inter, from the `wip` submodule, and the titles of the beginning in Roboto, the font of the
application. The colours are the ocean and the honey of the logo (`docs/DESIGN_SYSTEM.md`).

Measured on 2026-12-31, on 4 cores: 58.6 s of film in 65 s, 5.0 MB; 72 s with the files of the Store. The command of the
repository gave the film that the owner approved: its images differ from it by 45.8 dB (PSNR) at worst, and its sound by
0.4 % of its level.

### Data model and migrations

None: the film touches neither the data nor the settings.

### Interfaces

- `node kmp/tools/film/film.mjs [--store <folder>]`: writes `site/film.mp4`, `site/film.jpg` and `site/film-play.jpg`;
  with `--store`, also `trailer.mp4`, `trailer.png` and `hero.png` in the folder. Exit 0 when done, 1 when the film
  cannot be made, 2 on a wrong use or without a browser. It needs a JDK 21, Playwright with a Chromium (`NODE_PATH`
  when it is installed elsewhere), `ffmpeg` and the `wip` submodule.
- `kmp/tools/film/script.json`: `music` (`first`, the second of its first bar; `beats` a minute; `from`, the bar where
  the film starts; `cut`, the bar where it leaves the music and the one where it takes it again), `parts` (`id`, `at` in
  bars, `say`, where `*` surrounds what takes the accent colour, `note`), `end` in bars, `poster` in seconds.
- `FILM_OUT`: the folder where `FilmUiTest` writes, for the command only.
- `kmp/tools/film/MUSIC.md`: title, author, address, licence, day, SHA-256.

### Traceability

| Req. | Code | Tests |
|------|------|-------|
| R1 | `kmp/tools/film/film.mjs` (`encode`, `publish`) | `kmp/tools/test_film.py` |
| R2, R3 | `kmp/tools/film/script.json`, `kmp/tools/film/stage.js` | `kmp/tools/test_film.py` |
| R4, R5 | `FilmUiTest.kt`, `kmp/tools/film/stage.js` | `FilmUiTest.kt`, `kmp/tools/test_film.py` |
| R6 | `kmp/tools/film/film.mjs` | `kmp/tools/test_film.py` |
| R7 | `kmp/tools/film/film.mjs` (`ready`, `encode`), `kmp/tools/film/MUSIC.md` | `kmp/tools/test_film.py` |
| R8 | the six home pages, `site/style.css` | `kmp/tools/test_film.py` |
| R9 | `README.md`, `README.fr.md` | `kmp/tools/test_film.py` |
| R10 | `fastlane/metadata/android/en-US/video.txt` | `kmp/tools/test_film.py` |
| R11 | `kmp/tools/film/film.mjs` (`STORE`), `kmp/tools/film/stage.js` (`hero`) | |

### Decisions and pitfalls

- **Images drawn one by one, not a screen recorded** (2026-12-31): a recording depends on the speed of the machine,
  drops images and blurs the text when it is enlarged. HERMES makes its film the same way (`docs/spec/film.md` there);
  each keeps its own stage, since one films pages and the other a phone, and they share no scene.
- **The screens come from a test** (2026-12-31), not from the option that makes the screenshots of the stores
  (`publication.md`): CI runs it on every pull request, so that a change of the interface says at once that the film is
  out of date.
- **One day, one idea** (2026-12-31): the film opens on what everyone knows, a list that does not say where to start, and
  answers it in one sentence. A part on habits was drawn, then taken out: it broke the thread of the day, and the film
  went over 60 s.
- **"You plan 45 minutes", then "Machine learning says 1 h 30"** (2026-12-31): two real states of the same task, with the
  duration typed, then left to the model. The three tasks under the estimate show where it comes from.
- **Text at 115 % in the application, 100 % in the evening** (2026-12-31): the largest text that fits is read better on a
  phone. At 115 %, the label "Time slot / deep work" leaves its button on a screen of 412 dp, which the evening shows.
- **Four bars of the music left out** (2026-12-31): its return then falls on the logo, and the calm on the evening. Bars
  11 and 15 sound alike, so the join is not heard.
- **No version number** in the film, like the listings and the home pages (`publication.md`).
- **The film is in the repository, and a person decides when to make it again** (2026-12-31): 5 MB more in the history
  each time, for a film that somebody looked at. Rejected: a film made by CI at each release, which nobody would look at
  before it is published; a file of the GitHub release, since the site loads nothing from another origin.
- **Under the download buttons, not above** (2026-12-31): a visitor who comes to download finds the buttons first, and
  the film is the next thing they see. The two README files have the same order (owner, 2026-12-31: the film below the
  logo, the badges and the introduction); it first came there right under the title.
- **`video.txt` in `en-US` only** (2026-12-31): F-Droid takes from it what another language lacks, as for the images.
- **A film apart for the Microsoft Store** (2026-12-31): its page "App screenshots, images, and trailers"
  (https://learn.microsoft.com/en-us/windows/apps/publish/publish-your-app/msix/screenshots-and-images, read that day)
  asks for groups of half a second, two B images and sound at 384 kb/s. It also asks for 50 Mb/s, which is not followed:
  these plain images need 3 Mb/s. The file weighs 23 MB, and stays out of the repository. A trailer comes at the top of
  a listing only with a "16:9 Super hero art", which the page wants without text and without the interface: hence tasks
  in disorder, the dial, and tasks in order, drawn for it.

### Open questions

None.

# Spring Lab

A free, public website that teaches Spring Boot 4.2 in depth: you guess what Spring will do, then
replay what a real Spring application did. It is the sibling of Angular Lab. You need basic Java:
classes, interfaces, collections and records.

There are three levels, each with nine topics and its own final project. The three final projects
are not written yet.

| Level          | For somebody who                        | Lessons |
| -------------- | --------------------------------------- | ------- |
| First steps    | knows basic Java                        | 33      |
| Consolidation  | can build an API and wants a whole app  | 35      |
| Deep knowledge | ships Spring apps and wants to know why | 37      |

Lessons become available as they are written: a lesson with `load` in the curriculum is
prerendered and linked; every other lesson says "Coming soon" and is never a link. Every lesson ends
with "Now build it": a task for your own project, how to know it works, and a hidden solution.

A lesson counts as done after its first run; that is remembered in the browser's `localStorage`
(key `spring-lab:done`), and lessons still work without it. Once a first lesson is done, the home
page shows how many are done and a link to continue with the next written one, each level with a
done lesson shows a bar, and a topic opens its first lesson that is not done. There is no backend,
account or cookie, and the prerendered pages show none of it.

## Setup

Needs Node 24.22.3 (see `site/.nvmrc`) and JDK 25 or newer. The Maven wrapper is included.

```sh
cd site
nvm use
npm ci
npx playwright install chromium
```

`./mvnw test` in `runs/` also needs Docker running, with its `docker` command: lessons in Consolidation
and Deep knowledge run against PostgreSQL in a container, and one builds an image. The first run
downloads the images. The site does not need Docker.

## Commands

In `runs/`, the Spring code of the lessons:

| Command                                    | What it does                                            |
| ------------------------------------------ | ------------------------------------------------------- |
| `./mvnw test`                              | Runs the lessons, checks the facts, rewrites recordings |
| `./mvnw -pl deep-knowledge/beans -am test` | The same, for one topic                                 |

In `site/`, the website:

| Command         | What it does                                                       |
| --------------- | ------------------------------------------------------------------ |
| `npm start`     | Development server on http://localhost:4200                        |
| `npm run build` | Prerendered static site in `dist/spring-lab/browser`               |
| `npm run lint`  | ESLint and a Prettier format check                                 |
| `npm test`      | Unit tests, once (Vitest through `ng test`)                        |
| `npm run e2e`   | Builds, then runs Playwright against the static output (port 4700) |

To run browser tests in two checkouts at once, give one another port: `E2E_PORT=4701 npm run e2e`.

## How recordings work

The site has no server. Each lesson's runs happen when the tests run: `./mvnw test` in `runs/`
starts real Spring applications, sends them real requests, checks what the lesson says about them
and writes `site/src/app/lessons/<slug>/recording.json`. The page takes its results and the code of
the run from that file.

The recording is committed, so the site builds without Java. Never edit it by hand: change the code
in `runs/` and run the tests again.

## Hosting

The build is static files. `index.html` is the home page. Each level has its own
`learn/<level>/index.html`, and each written lesson its own `learn/<topic>/<lesson>/index.html`.
`404/index.html` is the not-found page: the host must serve it, with status 404, for any URL that
has no file.

## Structure

```
runs/                      Maven project with the Spring code of the lessons
  common/                  Recording, which writes a lesson's recording.json
  <level>/<topic>/         one module for each topic, with only the starters it needs
    src/main/java/         one package for each written lesson
    src/test/java/         runs and checks each lesson
  <level>/testing/         test helpers that several topics of a level need
site/                      Angular static site
  src/styles.css           design tokens and global styles
  src/app/
    app.ts, app.html       shell: skip link, header, main; focus after navigation
    app.routes.ts          "/", "/learn/:level", "/learn/:topic/:lesson", not found
    curriculum.ts          the only list of levels, topics and lessons
    curriculum/            one file per level: first-steps, consolidation, deep-knowledge
    progress.ts            done lessons, saved in this browser
    syllabus-progress.ts   what they add up to: counts, and which lesson comes next
    theme.ts               device theme, until the visitor chooses
    home/                  opening question, your progress and the three levels
    level/                 level page and its topic tree
    lesson/                lesson page and the pieces lessons are built from
      lesson-page          link to the level, heading, lesson body, lessons of the topic
      experiment           predict, run, answer
      setting              one thing the visitor changes before a run, as a group of radios
      code-sample          code with one piece marked
      code-behind          "The code behind it": the samples, under any "intro" paragraphs
      deep-dive            "In depth": sections in two columns, one on phones
      build-it             "Now build it": the task, and the solution in a <details>
      db-table             a database table with its rows
      test-run             what a run of the visitor's tests printed
      lesson.css           styles of the words around a run, captioned code and start status
    lessons/               one folder for each written lesson, with its recording.json
    not-found-page.ts
  e2e/                     browser tests and the static server they run against; registry.ts
                           tells them which lessons are written
odd/tasks/spring-lab.md    the specification
```

## Adding a lesson

1. Write the Spring code in the topic's module, `runs/<level>/<topic>/`, in a package for the lesson,
   with a test that runs it, asserts every claim the lesson makes and saves what happened with
   `Recording.save("<lesson-slug>", ...)`. A new topic needs its own `pom.xml` and a line in the
   level's: a starter changes every application on its classpath, so topics never share a module.
   Run `./mvnw test`; run it twice, and the recording must not change.
2. Write its component in `site/src/app/lessons/<lesson-slug>/`. It reads results and code from
   `recording.json`, gets a required `slug` input and calls `Progress.complete(slug())` on its first
   run.
3. Build it from the pieces in `site/src/app/lesson/`, and list `lesson.css` first in `styleUrls`:

   - `<app-experiment>`: predict, run, answer. Mark what goes above the question with `setup` and
     what the visitor watches with `stage`; the rest is the answer, in an element with class
     `answer`. `choices` are numbers or short texts.
   - `<app-setting>`: each thing the visitor changes before a run.
   - `<app-code-sample>`: every piece of code. To caption one, put it in a `<figure>` with a
     `<figcaption>`.
   - `<app-code-behind>`: "The code behind it", after the experiment. Paragraphs marked `intro` go
     above its samples.
   - `<app-deep-dive>`: "In depth", one `<section>` with an `<h3>` for each point.
   - `<app-build-it>`: "Now build it", last (step 5).
   - `lesson.css`: the lesson page's grid, the `setup` text, `answer`, the `note` under the stage,
     captions, and `status` for whether an application started.

   The lesson page is a two-column grid: anything else after the experiment takes
   `grid-column: 1 / -1`. The component's styles also reach what it puts inside the shared pieces,
   so scope element selectors such as `h3`, `ol` or `li` to the part they are for. The
   `rise` animation is global, in `styles.css`.

4. Add `load` to the lesson's entry in the level's file, `site/src/app/curriculum/<level-slug>.ts`:

   ```ts
   load: () => import('../lessons/my-lesson/my-lesson').then((m) => m.MyLesson),
   ```

   That is what makes it available: its page is prerendered, and the level page and the lesson list
   link to it. Without `load` it says "Coming soon". The tests read this from the curriculum, so
   writing a lesson changes no shared test.

5. End the lesson with `<app-build-it>`: a `task` for the visitor's own project, a `done-when` they
   can see with their own eyes, and a `solution`, hidden until asked for. The solution's Java comes
   from `recording.json` too, and a test in `runs/` proves that it does what `done-when` says.
   `how-many-objects` and its `BuildItTest` are the example.

## Licence

[MIT](LICENSE): use, change and share it, and keep the copyright notice.

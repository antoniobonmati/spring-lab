# Spring Lab

The spec is `odd/tasks/spring-lab.md`. Read it up to `## Log` before changing anything.

## Environment

Node 24.22.3 (`site/.nvmrc`) and JDK 25 or newer. No environment variables, secrets, analytics or
external requests, and no UI, animation or state library.

## Spring claims and recordings

- Every claim a lesson makes about Spring needs a test in `runs/`.
- The results and the code of a lesson's runs come from its `recording.json`, never typed into the
  site. `./mvnw test` in `runs/` writes it; never edit it by hand. Commit it with the code that
  produced it.
- A test that calls a web server on a random port starts it with `--server.address=127.0.0.1` and
  calls `127.0.0.1`: another program may already hold that port there.

## Angular practices

These apply to `site/`. Visitors are never shown its code, but keep it idiomatic.

- Follow `site/node_modules/@angular/core/resources/best-practices.md` of the installed version.
- Signals, `computed()` and `input()`; native control flow; `host` bindings; `@Service()`.
- Do not set `standalone` or `changeDetection`; the defaults are what we want.
- Every lesson ends with `<app-build-it>`; its solution comes from `recording.json` and a test in
  `runs/` proves it.
- Counts of done lessons and the next lesson come only from `src/app/syllabus-progress.ts`.
  Progress stays in `localStorage` and is read after the first render.
- Tests never repeat which lessons are written: they read the registry (`e2e/registry.ts`), or use
  a small one of their own.
- Levels, topics and lessons come only from `src/app/curriculum.ts`, which keeps one file per
  level in `src/app/curriculum/`. Topic and lesson slugs are unique across levels. A lesson is
  available when its entry has `load`; an unavailable lesson is never a link.
- A lesson lives in `src/app/lessons/<slug>/` and is built from the pieces in `src/app/lesson/`.
  "Adding a lesson" and "Structure" in `README.md` say how.
- Use those pieces. Add a new shared one only when two lessons need it, and never a second version
  of an existing one.
- Colours come from the tokens in `src/styles.css` and must work in both themes.
- Keep `inlineCritical` off in `angular.json`: inlined CSS drops the saved-theme rules.

## Checks

Test behaviour first. After changing Spring code, in `runs/`:

```sh
./mvnw test
```

In `site/`:

```sh
npm run lint
npm test
npm run e2e
```

`E2E_PORT` gives the browser tests another port than 4700.

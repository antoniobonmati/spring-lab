# Spring Lab

Public, free website that teaches Spring Boot 4.2 in depth: predict, run, watch, understand. The sibling of `~/IdeaProjects/angular-lab`.
Branches: `feat/first-lesson` → `feat/three-levels` → one per level · Delivery: one reviewed slice at a time, `ask-on-risk` · Test runners: JUnit through `./mvnw test` in `runs/`; Vitest and Playwright in `site/`.

## Specs

- S1: "i want the same in doing for angular lab but for springboot".
- S2 (how demos run, chosen by the owner): "Recorded real runs": "Spring tests run every combination at build time and save the real results; the site replays them. Free static hosting, no server, but visitors only get the prepared options."
- S3 (place, chosen by the owner): "New repo: spring-lab": "Separate site beside angular-lab, reusing its design and lesson pieces by copying them. angular-lab stays untouched, but shared fixes must be made twice."
- S4 (starting point, chosen by the owner): "Basic Java": "Classes, interfaces, collections and records. Lessons start directly with Spring".
- S5 (from S1, as angular-lab is today): three levels with nine topics each and a final project; home opens with a guess-first question; a level page shows its topics; an unwritten lesson says "Coming soon" and is never a link; progress stays in the visitor's browser; responsive, keyboard, light and dark, reduced motion; English; no accounts.
- S6 (assumption): the site is an Angular 22 static site, because S3 copies angular-lab's. Visitors are never shown its code.
- S7 (guide lesson, assumption): "One bean, how many objects?" in Deep knowledge. A panel and a header each get a `CartStore`; three HTTP requests arrive. Singleton, prototype and request scope are run for real. The numbers of the replay, the answers and all the Java shown come from the recording, never typed into the site. Explanations are written by hand; tests in `runs/` prove the facts they state. An answer that no single recorded value decides is a sentence, and the lesson's unit test checks the recorded fact behind it.
- S8: what a lesson claims about Spring is checked by a test in `runs/`.
- S9 (syllabus, proposed; the owner asked to go on with it): the titles in `site/src/app/curriculum/`.
- S10 (progress): "Add something to keep track of the proggress locally i do not think is necesary a backend. If it is keep in mind the free hosting." No backend: it stays in `localStorage`, so hosting stays static and free. Home shows how many lessons are done and a link to continue with the next one; each level shows a bar; a topic opens its first lesson that is not done. A new visitor sees none of it until a first lesson is done.
- S11 (as angular-lab): every lesson ends with "Now build it", a small task for the visitor's own project and editor, how to know it works, and a hidden solution proven by a test in `runs/`. It never changes progress.
- S12 (technical decision): one Maven module for each topic. A starter changes every application on its classpath: with one shared module, the first lesson with Spring Security would lock the endpoints of all the others.
- S13 (three agents): "do the same as angular lab divide in 3 pages divide task and launch the agents". Each level has its own task file, branch, worktree and test port, and writing a lesson in one level changes no file that another level has to change.

## Tasks

- [x] T1 (S2, S7, S8) Spring project that runs and records the guide lesson. Route: parent inline. Commit: `feat: record real bean scope runs`.
- [x] T2 (S1, S3-S6, S9) Site copied from angular-lab, with the Spring syllabus. Route: parent inline; tests and docs by gentle-ai-worker (context backstop). Commit: `feat: add the site with the Spring syllabus and guide lesson`.
- [x] T3 (S2, S5, S7) Guide lesson and opening question, replaying the recording. Route: parent inline. Commit: with T2, because the home page needs the lesson.
- [x] T8 (S12) One Maven module for each topic; the guide lesson's "Now build it" solution. Route: parent inline. Commit: `refactor: give each topic its own Maven module`.
- [x] T5 (S10, S11, S13) Shared site parts: "Now build it", progress, tests that read the registry, a test port that can be chosen. Route: gentle-ai-worker (context backstop). Commit: `feat: keep progress and end lessons with a task to build`.
- [x] T12 (S13) One set of shared lesson pieces, after the first topic of each level. Route: gentle-ai-worker (context backstop); fixes by the parent. Commit: `refactor: build every lesson from one set of pieces`.
- [x] T9 Write First steps (33 lessons). Own agent: `odd/tasks/first-steps.md`.
- [x] T10 Write Consolidation (35 lessons). Own agent: `odd/tasks/consolidation.md`.
- [x] T11 Write Deep knowledge (37 lessons). Own agent: `odd/tasks/deep-knowledge.md`.
- [ ] T13 The three final projects (F10, C10, D10): proposed in the level files, not built. Waits for the owner.
- [ ] T7 Deploy. Needs the owner's hosting account and explicit permission to publish.

## Log

- L1 (original request, verbatim): "i want the same in doing for angular lab but for springboot"
- L2 (owner answers, verbatim): "Recorded real runs (Recommended)"; "New repo: spring-lab (Recommended)"; "Basic Java (Recommended)".
- L3: The site starts from angular-lab commit b454a87. Its uncommitted "Now build it" work was left out.
- L4: T1 to T3 checked: 7 JUnit tests on JDK 27 (compiled for 25); lint clean, 33 unit tests, 6 prerendered routes and 46 Playwright tests at 390 and 1440 px on Node 24.22.3. Real runs: singleton 1 object (header shows 1, 2, 3), prototype 2 (0, 0, 0), request 3 (1, 1, 1). Playwright uses port 4700 so it never meets angular-lab's 4600. The Angular favicon was replaced. Not checked: screen readers, Safari, Firefox, real phones.
- L5: The slice is far past 400 lines because it copies the site, its lock file and the Maven wrapper; the slice boundary is this branch.
- L6: Syllabus proposed: First steps 33 lessons, Consolidation 35, Deep knowledge 37. Next step: the owner reviews it and the guide lesson (T4).
- L7: Independent verification (item 5: new dependencies and wrapper) passed the clean-clone setup, the lock file and the wrapper, but found S7 and S8 unmet: hand-written Java in "In depth", a typed answer on the home page, and no test that a request store is created on first use. Fixed: both snippets are now classes in `runs/` read from the recording, the answer is read from the recording, and the test exists. S7, an assumption of ours, now says that explanations are prose.
- L8: The native review of the whole branch was refused as too large (`lens_context_budget_exceeded`). It stays due before publishing.
- L9 (owner request, verbatim): "Once the first is done. do the same as angular lab divide in 3 pages divide task and launch the agents. Add something to keep track of the proggress locally i do not think is necesary a backend. If it is keep in mind the free hosting. Tell angular lab your choice to replicate". Read as yes to the syllabus and the lesson format, so T4 is done and T6 became T9 to T11.
- L10: T5 and T8 checked by the parent: 10 JUnit tests, lint clean, 59 unit tests, 50 Playwright tests. With one extra lesson temporarily written in each level, all of them passed unchanged. Not checked: screen readers, Safari, Firefox, real phones.
- L11: This session launches T9, T10 and T11, checks each topic and commits it. No push, no deploy.
- L12: The first topic of each level is written (11 lessons), checked and merged into `feat/three-levels`. Each agent had invented its own shared styles and controls; T12 made them one set. Also fixed: `rise` never ran where a file did not declare it, and four lessons shrank their "In depth" subheadings. The level branches take `feat/three-levels` between topics.
- L13: Second round merged: F2, F3, C2, C3, D2, D3. 36 of 105 lessons are written. On the merged branch: all JUnit tests pass and no recording changes, lint clean, 343 unit tests, 122 Playwright tests. The whole `./mvnw test` takes about a minute. Test helpers were being copied between topics, so each level may have one `testing` module.
- L14: Third round merged: F4-F6, C4, C5, D4, D5. 64 of 105 lessons are written. On the merged branch: 343 JUnit tests and no recording changes, lint clean, 564 unit tests, 176 Playwright tests. `./mvnw test` takes about two minutes. Two agents running Testcontainers at once made Docker refuse a connection once; the rerun passed.
- L15: Fourth round merged for First steps (F7-F9) and Consolidation (C6, C7). 81 of 105 lessons are on this branch; First steps has all 33, and its final project is proposed (F10) and waits for the owner. On the merged branch: 416 JUnit tests and no recording changes, lint clean, 676 unit tests, 210 Playwright tests. D6 and part of D7 are still in the Deep knowledge worktree after a rate limit. D8 and D9 move to their own worktree, `../spring-lab-production`, branch `feat/production`, test port 4704.
- L16: All 105 lessons are written and merged. On the merged branch: 557 JUnit tests in about five minutes with no recording changes, lint clean, 882 unit tests, 256 Playwright tests, 105 prerendered lesson pages, 4.6 MB. An earlier run failed in `ThreadsThatCostLittleTest` because the Mac slept past a 30-second connection limit; use `caffeinate -i ./mvnw test` when it may sleep. Not checked: screen readers, Safari, Firefox, real phones.
- L17: Independent verification of all lessons found S7 and S8 unmet in places: a forgotten `SHOP_SECRET` became a known secret, a management port was called closed when it is not, wrong statements about signing keys, CSRF refusals and connections, a retry key that dropped a second genuine order, and answers typed into 39 lessons. All fixed: each corrected Spring statement has a test, 19 lessons derive their answer from the recording and 20 check the fact behind it. After the fixes: 568 JUnit tests twice with identical recordings, lint clean, 903 unit tests, 256 Playwright tests. The verifier read the security, transaction, concurrency and event lessons in full and the others in part.

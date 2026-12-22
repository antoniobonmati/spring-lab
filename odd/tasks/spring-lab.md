# Spring Lab

Public, free website that teaches Spring Boot 4.2 in depth: predict, run, watch, understand. The sibling of `~/IdeaProjects/angular-lab`.
Branch: `feat/first-lesson` · Delivery: one reviewed slice at a time, `ask-on-risk` · Test runners: JUnit through `./mvnw test` in `runs/`; Vitest and Playwright in `site/`.

## Specs

- S1: "i want the same in doing for angular lab but for springboot".
- S2 (how demos run, chosen by the owner): "Recorded real runs": "Spring tests run every combination at build time and save the real results; the site replays them. Free static hosting, no server, but visitors only get the prepared options."
- S3 (place, chosen by the owner): "New repo: spring-lab": "Separate site beside angular-lab, reusing its design and lesson pieces by copying them. angular-lab stays untouched, but shared fixes must be made twice."
- S4 (starting point, chosen by the owner): "Basic Java": "Classes, interfaces, collections and records. Lessons start directly with Spring".
- S5 (from S1, as angular-lab is today): three levels with nine topics each and a final project; home opens with a guess-first question; a level page shows its topics; an unwritten lesson says "Coming soon" and is never a link; progress stays in the visitor's browser; responsive, keyboard, light and dark, reduced motion; English; no accounts.
- S6 (assumption): the site is an Angular 22 static site, because S3 copies angular-lab's. Visitors are never shown its code.
- S7 (guide lesson, assumption): "One bean, how many objects?" in Deep knowledge. A panel and a header each get a `CartStore`; three HTTP requests arrive. Singleton, prototype and request scope are run for real. The numbers and the Java shown on the page come from the recording, never typed into the site.
- S8: what a lesson claims about Spring is checked by a test in `runs/`.
- S9 (syllabus, proposed, waits for the owner): the titles in `site/src/app/curriculum/`.

## Tasks

- [ ] T1 (S2, S7, S8) Spring project that runs and records the guide lesson. Route: parent inline. Commit: `feat: record real bean scope runs`.
- [ ] T2 (S1, S3-S6, S9) Site copied from angular-lab, with the Spring syllabus. Route: parent inline. Commit: `feat: add the site with the Spring syllabus`.
- [ ] T3 (S2, S5, S7) Guide lesson and opening question, replaying the recording. Route: parent inline. Commit: with T2, because the home page needs the lesson.
- [ ] T4 (S9) The owner reviews the syllabus and the lesson format.
- [ ] T5 (S5) "Now build it" at the end of lessons, once angular-lab's version is finished.
- [ ] T6 The remaining lessons, First steps topic by topic. Waits for T4.
- [ ] T7 Deploy. Needs the owner's hosting account and explicit permission to publish.

## Log

- L1 (original request, verbatim): "i want the same in doing for angular lab but for springboot"
- L2 (owner answers, verbatim): "Recorded real runs (Recommended)"; "New repo: spring-lab (Recommended)"; "Basic Java (Recommended)".
- L3: The site starts from angular-lab commit b454a87. Its uncommitted "Now build it" work was left out.

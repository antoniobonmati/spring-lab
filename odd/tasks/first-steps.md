# First steps

The task for one agent: write the 33 lessons and the final project of the First steps level.
Branch: `feat/first-steps`, from `feat/three-levels` · Worktree: `../spring-lab-first-steps` · Test port: 4701

## Start

1. Work only inside the worktree. If it is not there:

   ```sh
   git worktree add ../spring-lab-first-steps -b feat/first-steps feat/three-levels
   cd ../spring-lab-first-steps/site && npm ci
   ```

2. Read `AGENTS.md`, `odd/tasks/spring-lab.md` up to its Log, "Adding a lesson" in `README.md`, and the
   guide lesson: `runs/deep-knowledge/beans/` and `site/src/app/lessons/how-many-objects/`.
3. Titles and order are in `site/src/app/curriculum/first-steps.ts`. Continue at the first unchecked task.

## Specs

The visitor knows basic Java: classes, interfaces, collections and records (S4). They know nothing about Spring, HTTP or SQL.

- Each lesson follows the guide: a question the visitor predicts, the recorded run of real Spring that
  answers it, why, the code behind it, "In depth", and "Now build it" with a solution proven by a test (S11).
- One question per lesson, and the answer should surprise somebody. Not every question is a number: use
  the kind of choice that fits it.
- Each claim about Spring is proven by a test in `runs/` (S8). Results and Java come from the recording (S7).
- A recording is the same after every run: no times, thread ids, random ports, hashes or generated keys.
- Use a new word only after showing what it means. A lesson uses only what earlier lessons taught.
- Teach today's Spring Boot 4.2 from the start: constructor injection, records for data, `@RestController`,
  `ProblemDetail`, Spring Data JPA. No field injection and no XML.
- Leave scopes, proxies, auto-configuration and transaction rules to the later levels; link nothing unwritten.
- "Create and run your first application" cannot run a terminal in the browser: the visitor predicts what
  a new project answers and which file to change. Its commands are run for real before it is done.
- The database is H2 in memory, so running these lessons needs no Docker.

## Working next to the other two levels

- Yours: `runs/first-steps/`, `site/src/app/curriculum/first-steps.ts`, `site/src/app/lessons/<your lessons>/`,
  `site/e2e/first-steps/`, this file.
- One Maven module for each topic, `runs/first-steps/<topic-slug>/`, listed in `runs/first-steps/pom.xml`, with only the
  starters that topic needs (S12).
- Shared: `site/src/app/lesson/` and `site/e2e/lesson-checks.ts`. Build every lesson from these pieces.
  Add a new one, in its own file, only when two of your lessons need it, never a second version of an
  existing one. Change an existing piece only when you must, and say so in your report.
- Test helpers that two of your topics need (a database, an HTTP client, a log reader) live once, in
  `runs/first-steps/testing/`, a module the topics use with test scope. Do not copy them from topic to topic.
- Do not edit `runs/common/`, `runs/pom.xml`, the other levels, `odd/tasks/spring-lab.md`, or a title
  without the owner's yes.
- Run browser tests with `E2E_PORT=4701 npm run e2e`, so the agents never test each other's build.
- While working, test one topic: `./mvnw -pl first-steps/<topic-slug> -am test`.

## Delivery

- One commit per lesson: `feat: add the <title> lesson`, with its tests. All checks in `AGENTS.md` pass.
- Look at each lesson at 390 and 1440 px, light and dark, before you check it off.
- Work topic by topic and report at the end of each one. The session that launched the agents checks
  each topic and commits it.
- Do not push, open a pull request, or merge. Those are the owner's decisions.

## Tasks

- [x] F1 Your first application (4 lessons): from an empty folder to a program that answers.
- [x] F2 First beans (4): who creates the objects, and how to ask for one.
- [x] F3 First endpoints (5): a URL reaches a method; path, query, JSON in and out.
- [x] F4 Check the input (3): reject what makes no sense and say why.
- [x] F5 Status codes (3): created, missing, and one place for errors.
- [x] F6 Settings (4): values outside the code, one profile for each place, no secrets.
- [x] F7 First database (4): save, find, query by method name, change and delete.
- [x] F8 Layers (3): controller, service, repository, and what the API shows.
- [x] F9 First tests (3): a plain class, an endpoint, a fake.
- [ ] F10 Final project: a reading list API that needs all nine topics. Propose its scope to the owner first.

## Final project proposal

For the owner to decide; not built. A reading list API: the books you want to read, are reading and have finished.
One project grown in nine steps, each ending with something the visitor sees.

- Your first application and First beans: a new project; its controller asks a `ReadingList` bean in the constructor. `/books` answers.
- First endpoints and Check the input: list, one, by author, add from JSON; title required, pages at least 1. `curl -i` shows 400.
- Status codes: 201 with Location, 404, 204 on delete, one place for errors as ProblemDetail. `curl -i` shows each status.
- Settings: `reading.max-open=3` in a record. The fourth open book answers 409; change the line, restart, and it is accepted.
- First database: an entity and a repository on H2 in a file. The list is still there after a restart.
- Layers: the limit lives in the service, answers are records, and a private note never appears in a GET.
- First tests: the limit as a plain test, one endpoint test, one with a mock. `./mvnw test` fails if the limit is off by one.

Left out: users and sign-in, authors in a table of their own, migrations, paging, a database server and deployment.

## Log

- L1: Created from `odd/tasks/spring-lab.md`, S12 and S13.
- L2: F1 written, not committed yet. The start.spring.io commands were run for real (on port 4711; its default is now
  Spring Boot 4.2.1, the runs use 4.2.0). Shared piece added: `site/src/app/lesson/lesson-text.css`.
- L3: F2 written, not committed: module `first-beans`, four lessons; `./mvnw test`, lint, unit and browser tests passed. No shared
  piece added or changed.
- L4: F3 written, not committed: module `first-endpoints`, five lessons; `./mvnw test`, lint, unit and browser tests passed. No
  shared piece added or changed. Stray empty file to delete before committing: `site/src/app/lessons/ask-for-it-in-the-constructor.tmp`.
- L5: F4 written, not committed: module `validation`, three lessons; `Web.java` now lives once in the module
  `runs/first-steps/testing/`; `./mvnw test`, lint, unit and browser tests passed. No shared site piece added or changed.
- L6: F5 written, not committed: module `status-codes`, three lessons; `./mvnw test`, lint, unit and browser tests passed. No
  shared site piece added or changed.
- L7: F6 written, not committed: module `settings`, four lessons; `./mvnw test`, lint, unit and browser tests passed. A second
  full `./mvnw test` stopped in Consolidation with "Could not connect to Ryuk"; the three new First steps modules passed again
  with identical recordings. No shared site piece added or changed.
- L8: F7 written, not committed: module `first-database`, four lessons; `./mvnw test`, lint, unit and browser tests passed. Shared piece
  added: `site/src/app/lesson/db-table.ts`; `Web.put` added to `runs/first-steps/testing/`.
- L9: F8 written, not committed: module `layers`, three lessons; `./mvnw test`, lint, unit and browser tests passed. No shared piece added
  (`db-table.ts` of L8: its narrow first column now applies only when there is a second one).
- L10: F9 written, not committed: module `first-tests`, three lessons; the shown tests live in its `src/main/java` and JUnit's launcher
  runs them. `./mvnw test`, lint, unit and browser tests passed; the same files were also run with `./mvnw test` in a scratch project.
  Shared piece added: `site/src/app/lesson/test-run.ts`. F10 proposed above; README's list of pieces does not name the two new ones.

# Consolidation

The task for one agent: write the 35 lessons and the final project of the Consolidation level.
Branch: `feat/consolidation`, from `feat/three-levels` · Worktree: `../spring-lab-consolidation` · Test port: 4702

## Start

1. Work only inside the worktree. If it is not there:

   ```sh
   git worktree add ../spring-lab-consolidation -b feat/consolidation feat/three-levels
   cd ../spring-lab-consolidation/site && npm ci
   ```

2. Read `AGENTS.md`, `odd/tasks/spring-lab.md` up to its Log, "Adding a lesson" in `README.md`, and the
   guide lesson: `runs/deep-knowledge/beans/` and `site/src/app/lessons/how-many-objects/`.
3. Titles and order are in `site/src/app/curriculum/consolidation.ts`. Continue at the first unchecked task.

## Specs

The visitor finished First steps, or can already build an API with a database and a test.

- Each lesson follows the guide: a question the visitor predicts, the recorded run of real Spring that
  answers it, why, the code behind it, "In depth", and "Now build it" with a solution proven by a test (S11).
- One question per lesson, and the answer should surprise somebody. Not every question is a number: use
  the kind of choice that fits it.
- Each claim about Spring is proven by a test in `runs/` (S8). Results and Java come from the recording (S7).
- A recording is the same after every run: no times, thread ids, random ports, hashes or generated keys.
- Each lesson solves a problem that appears when an application grows. Show the problem first, then the fix.
- Compare choices honestly: say when the simpler one is enough.
- Lessons about schemas, locks and real databases run on PostgreSQL through Testcontainers, which needs
  Docker. Only running them needs it: the site is built from the committed recordings.
- "Passwords you cannot read back" and "Sign in with a session" use made-up accounts created by the test.
  No real accounts, no personal data, and no secret in the repository, not even a fake-looking one.
- Lessons about other services call a small server started by the test, never the internet.
- Propagation, isolation levels, tokens and the filter chain in detail belong to Deep knowledge.

## Working next to the other two levels

- Yours: `runs/consolidation/`, `site/src/app/curriculum/consolidation.ts`, `site/src/app/lessons/<your lessons>/`,
  `site/e2e/consolidation/`, this file.
- One Maven module for each topic, `runs/consolidation/<topic-slug>/`, listed in `runs/consolidation/pom.xml`, with only the
  starters that topic needs (S12).
- Shared: `site/src/app/lesson/` and `site/e2e/lesson-checks.ts`. Build every lesson from these pieces.
  Add a new one, in its own file, only when two of your lessons need it, never a second version of an
  existing one. Change an existing piece only when you must, and say so in your report.
- Test helpers that two of your topics need (a database, an HTTP client, a log reader) live once, in
  `runs/consolidation/testing/`, a module the topics use with test scope. Do not copy them from topic to topic.
- Do not edit `runs/common/`, `runs/pom.xml`, the other levels, `odd/tasks/spring-lab.md`, or a title
  without the owner's yes.
- Run browser tests with `E2E_PORT=4702 npm run e2e`, so the agents never test each other's build.
- While working, test one topic: `./mvnw -pl consolidation/<topic-slug> -am test`.

## Delivery

- One commit per lesson: `feat: add the <title> lesson`, with its tests. All checks in `AGENTS.md` pass.
- Look at each lesson at 390 and 1440 px, light and dark, before you check it off.
- Work topic by topic and report at the end of each one. The session that launched the agents checks
  each topic and commits it.
- Do not push, open a pull request, or merge. Those are the owner's decisions.

## Tasks

- [x] C1 A schema that grows (3 lessons): migrations with Flyway, and constraints.
- [x] C2 Related data (4): relations, and how many queries they cost.
- [x] C3 Transactions (4): all or nothing, what rolls back, where it begins, two editors.
- [x] C4 API design (4): names, pages, versions, documentation.
- [x] C5 Security (5): filters, passwords, sessions, ownership, CORS.
- [x] C6 Other services (3): call, time out, retry.
- [x] C7 Best practices (4): packages, names, who may call what, logs.
- [x] C8 Tests you trust (4): slices, a real database, who may enter, clean data.
- [x] C9 Ready to run (4): one file, a container, health, a clean stop.
- [ ] C10 Final project: a team task board API that needs all nine topics. Propose its scope to the owner first.

## Log

- L1: Created from `odd/tasks/spring-lab.md`, S12 and S13.
- C1: three lessons in `runs/consolidation/schema/`, on `postgres:17.12-alpine`; `./mvnw test` now needs Docker.
- C2: four lessons in `runs/consolidation/relations/` (JPA on PostgreSQL); each records the real SQL Hibernate sent.
- C3: four lessons in `runs/consolidation/transactions/`; transaction begin, commit and rollback are recorded with a `TransactionExecutionListener`.
- C4: four lessons in `runs/consolidation/api-design/`; springdoc 3.3.0 is built on Spring Boot 4.2. `Database` and `SqlLog` moved to `runs/consolidation/testing/`.
- C5: five lessons in `runs/consolidation/security/`. Every account and password is made up by the test, and only the shape of a hash or session id is recorded.
- C6: three lessons in `runs/consolidation/other-services/`; the other side is a JDK `HttpServer` the test starts, held when it must be slow. Recordings keep status, order and counts, never times. Retries use Spring Framework's `@Retryable`.
- C7: four lessons in `runs/consolidation/best-practices/`; they run the Java compiler, real requests, ArchUnit 1.4.1 (preferred over Spring Modulith, being smaller) and captured log lines.
- C8: four lessons in `runs/consolidation/tests-you-trust/`; "Test who may enter" is in `tests-you-trust-security/`, because Spring Security would lock the other lessons' endpoints. The visitor's tests run through JUnit's launcher with `VisitorTests`, now in `testing/`.
- C9: four lessons in `runs/consolidation/ready-to-run/`; `./mvnw test` builds jars with the Spring Boot plugin, starts them in processes of their own and builds images on `eclipse-temurin:25.0.1_8-jre-alpine` with the `docker` command, removing them afterwards. That module takes about a minute.

## Final project proposal

A team task board API: sign in, see your boards, add, move and finish tasks. Built in steps, one per topic.
1. Schema (Flyway, constraints): done when a second migration keeps existing tasks and a duplicate name is refused.
2. Related data: a board with its tasks; done when the SQL log shows the same query count for 1 and 20 tasks.
3. Transactions: moving a task also writes its history; done when a failure leaves neither, and a stale edit gets 409.
4. API design: resource names, pages, OpenAPI; done when the generated document lists every address and a page holds 20.
5. Security: sessions, hashed passwords, board owners; done when nobody gets 401, a stranger 403, a member 200.
6. Other services: tell a fake notifier with a time limit and one retry; done when a silent notifier delays nobody.
7. Best practices: a package per feature; done when an ArchUnit test fails if a controller uses a repository.
8. Tests you trust: web slices and PostgreSQL in a container; done when `./mvnw test` passes twice, in any order.
9. Ready to run: jar, image, readiness with the database, graceful stop; done when `docker stop` loses no notification.
The visitor knows each step works from one test or command with an expected answer, as in "Now build it".
Left out: a front end, tokens and external sign in, email, file uploads, live updates, caching, message brokers, deployment.

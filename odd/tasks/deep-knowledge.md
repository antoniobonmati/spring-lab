# Deep knowledge

The task for one agent: write the 37 lessons and the final project of the Deep knowledge level.
Branch: `feat/deep-knowledge`, from `feat/three-levels` · Worktree: `../spring-lab-deep-knowledge` · Test port: 4703

## Start

1. Work only inside the worktree. If it is not there:

   ```sh
   git worktree add ../spring-lab-deep-knowledge -b feat/deep-knowledge feat/three-levels
   cd ../spring-lab-deep-knowledge/site && npm ci
   ```

2. Read `AGENTS.md`, `odd/tasks/spring-lab.md` up to its Log, "Adding a lesson" in `README.md`, and the
   guide lesson: `runs/deep-knowledge/beans/` and `site/src/app/lessons/how-many-objects/`.
3. Titles and order are in `site/src/app/curriculum/deep-knowledge.ts`. Continue at the first unchecked task.

## Specs

The visitor ships Spring applications and wants to know why they do what they do.

- Each lesson follows the guide: a question the visitor predicts, the recorded run of real Spring that
  answers it, why, the code behind it, "In depth", and "Now build it" with a solution proven by a test (S11).
- One question per lesson, and the answer should surprise somebody. Not every question is a number: use
  the kind of choice that fits it.
- Each claim about Spring is proven by a test in `runs/` (S8). Results and Java come from the recording (S7).
- A recording is the same after every run: no times, thread ids, random ports, hashes or generated keys.
- Explain the mechanism, and show it happening: which object, which query, which thread, which filter.
- Check claims against the source of the installed version as well as a test. Say when a behaviour is a
  default that can change, and name the setting.
- Lessons about isolation, locks and connections run on PostgreSQL through Testcontainers, which needs
  Docker. Only running them needs it: the site is built from the committed recordings.
- Thread, lock and timing lessons control the order with latches or barriers, never with sleeps, so each
  run is the same. Record what happened, not how many milliseconds it took.
- Tokens and keys are created by the test while it runs. No secret in the repository.

## Working next to the other two levels

- Yours: `runs/deep-knowledge/`, `site/src/app/curriculum/deep-knowledge.ts`, `site/src/app/lessons/<your lessons>/`,
  `site/e2e/deep-knowledge/`, this file.
- One Maven module for each topic, `runs/deep-knowledge/<topic-slug>/`, listed in `runs/deep-knowledge/pom.xml`, with only the
  starters that topic needs (S12).
- Shared: `site/src/app/lesson/` and `site/e2e/lesson-checks.ts`. Build every lesson from these pieces.
  Add a new one, in its own file, only when two of your lessons need it, never a second version of an
  existing one. Change an existing piece only when you must, and say so in your report.
- Test helpers that two of your topics need (a database, an HTTP client, a log reader) live once, in
  `runs/deep-knowledge/testing/`, a module the topics use with test scope. Do not copy them from topic to topic.
- Do not edit `runs/common/`, `runs/pom.xml`, the other levels, `odd/tasks/spring-lab.md`, or a title
  without the owner's yes.
- Run browser tests with `E2E_PORT=4703 npm run e2e`, so the agents never test each other's build.
- While working, test one topic: `./mvnw -pl deep-knowledge/<topic-slug> -am test`.

## Delivery

- One commit per lesson: `feat: add the <title> lesson`, with its tests. All checks in `AGENTS.md` pass.
- Look at each lesson at 390 and 1440 px, light and dark, before you check it off.
- Work topic by topic and report at the end of each one. The session that launched the agents checks
  each topic and commits it.
- Do not push, open a pull request, or merge. Those are the owner's decisions.

## Tasks

- [x] D1 Beans and scopes (5 lessons; the first is the guide and is written): life of a bean, two of one type, cycles, fresh objects.
- [x] D2 Auto-configuration (4): why a bean is there, how yours wins, your own starter.
- [x] D3 Proxies (4): self-invocation, what wraps a bean, aspects, limits.
- [x] D4 Persistence context (4): dirty checking, identity, lazy loading, batches.
- [x] D5 Transactions in depth (4): propagation, isolation, deadlocks, after the commit.
- [x] D6 Concurrency (4): threads and singletons, virtual threads, async, scheduled twice.
- [x] D7 Security in depth (4): the filter chain, tokens, other sign-ins, CSRF.
- [x] D8 Events and caches (4): events, caching, the same message twice, the outbox.
- [x] D9 Performance (4): find it first, the pool, tracing one request, startup.
- [ ] D10 Final project: one application that needs all nine topics. Propose its scope to the owner first.

## Final project proposal

A box office that sells the seats of one show, built in steps. Each step ends with a check the visitor runs.
1. Beans and scopes: one seat map, a basket for each request. Check: two requests never see each other's basket.
2. Auto-configuration: your own starter brings the payment client. Check: the conditions report lists it, and your bean replaces it.
3. Proxies: an aspect records every sale. Check: a sale started inside the class is recorded too.
4. Persistence context: the seats with their prices. Check: a test counts the queries.
5. Transactions in depth: two buyers ask for the last seat. Check: ordered by latches, exactly one gets it.
6. Concurrency: the receipt is made on another thread. Check: the buyer is answered while the receipt is held back.
7. Security in depth: buyers see their own tickets, door staff scan them with a token. Check: tests get 401, 403 and 200.
8. Events and caches: an outbox tells the printer, which drops repeats; the seat map is cached. Check: kill it after a sale's commit, restart, one ticket.
9. Performance: a pool of two and a slow payment service. Check: the seat map still answers, and both logs share a trace id.
Left out: a user interface, real payments and e-mail, a message broker, refunds, a second show, deployment and load tests.

## Log

- L1: Created from `odd/tasks/spring-lab.md`, S12 and S13.
- L2: D1 written: lessons 2-5 of Beans and scopes, recorded from Spring Boot 4.2.0. New shared pieces: `lesson/setting.ts`, `code-behind.ts`, `deep-dive.ts`, `lesson.css`. Checked against bytecode (no source jars installed). In Spring 7.1 an `@Async` bean in a permitted cycle no longer fails, so no lesson says it does.
- L3: D2 written: the four lessons of Auto-configuration (module `auto-configuration`, plus `greeting-starter`, the jar the starter lesson builds). Which setting wins starts a JVM of its own, the only way to give it variables, a jar and a folder.
- L4: D3 written: the four lessons of Proxies (module `proxies`, H2 and AspectJ). Results are read from what Spring itself logs about transactions and the cache. Checked against the installed 4.2.0: an `@annotation` pointcut does not match an annotation on an interface method, though `@Transactional` there works.
- L5: D4 written: the four lessons of Persistence context (module `persistence-context`, PostgreSQL), and `testing/` (artifact `deep-knowledge-testing`) with the database and SQL log. Calls and batches are counted at the JDBC connection. Found on the installed 4.2.0: with open-in-view, a change made in a `readOnly` or unannotated method is written by the next commit of the same request.
- L6: D5 written: the four lessons of Transactions in depth (module `transactions-in-depth`, PostgreSQL); `testing/` gained `JdbcWatch`. Found on the installed 4.2.0: a `save()` in an `AFTER_COMMIT` listener is lost without an error; `NESTED` does not work with JPA even when allowed; Hibernate's `PESSIMISTIC_WRITE` is `for no key update` on PostgreSQL.
- L7: D6 written: the four lessons of Concurrency (module `concurrency`, PostgreSQL). Order is controlled with latches and by watching for a blocked thread or lock. Found on the installed 4.2.0: `max-size` alone never grows the `@Async` pool; a lock held only while a scheduled job runs does not stop a second copy that fires a moment later.
- L8: D7 written: the four lessons of Security in depth (module `security-in-depth`; the sign-in server is Spring’s own, started by the test). Found on the installed Spring Security 7.2.0: with CSRF protection off, HTTP Basic with no cookie is forged like a session cookie; a resource server that reads its bearer token from a cookie exempts that request from CSRF protection.
- L9: D8 written: the four lessons of Events and caches (module `events-and-caches`, PostgreSQL); `testing/` gained `Jvm`, a process the outbox kills. Found on the installed 4.2.0: an event published in `@PostConstruct` never reaches `@EventListener` methods; `save()` of a handled message id merges and fails nothing; `TransactionExecutionListener.afterCommit` runs after the after-commit listeners.
- L10: D9 written: the four lessons of Performance (module `performance`, PostgreSQL, Brave with no exporter, `process-aot` for one application); `testing/` gained `OtherService`. Found on the installed 4.2.0: with open-in-view a request keeps its connection after its transaction; `spring.task.execution.propagate-context` is off by default. D10 proposed above, not built.

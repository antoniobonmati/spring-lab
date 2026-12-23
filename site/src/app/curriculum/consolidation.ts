import { Level } from './level';

export const CONSOLIDATION: Level = {
  slug: 'consolidation',
  title: 'Consolidation',
  summary: 'You can build an API. Build a whole application that a team can keep changing.',
  groups: [
    {
      title: 'The data',
      topics: [
        {
          slug: 'schema',
          title: 'A schema that grows',
          question: 'How does the database change safely?',
          lessons: [
            {
              slug: 'your-first-migration',
              title: 'Your first migration',
              load: () =>
                import('../lessons/your-first-migration/your-first-migration').then(
                  (m) => m.YourFirstMigration,
                ),
            },
            {
              slug: 'change-a-table-that-has-data',
              title: 'Change a table that has data',
              load: () =>
                import('../lessons/change-a-table-that-has-data/change-a-table-that-has-data').then(
                  (m) => m.ChangeATableThatHasData,
                ),
            },
            {
              slug: 'let-the-database-say-no',
              title: 'Let the database say no',
              load: () =>
                import('../lessons/let-the-database-say-no/let-the-database-say-no').then(
                  (m) => m.LetTheDatabaseSayNo,
                ),
            },
          ],
        },
        {
          slug: 'relations',
          title: 'Related data',
          question: 'What is loaded, and when?',
          lessons: [
            {
              slug: 'one-to-many',
              title: 'One to many',
              load: () => import('../lessons/one-to-many/one-to-many').then((m) => m.OneToMany),
            },
            {
              slug: 'one-query-or-a-hundred',
              title: 'One query, or a hundred?',
              load: () =>
                import('../lessons/one-query-or-a-hundred/one-query-or-a-hundred').then(
                  (m) => m.OneQueryOrAHundred,
                ),
            },
            {
              slug: 'who-owns-the-relation',
              title: 'Who owns the relation?',
              load: () =>
                import('../lessons/who-owns-the-relation/who-owns-the-relation').then(
                  (m) => m.WhoOwnsTheRelation,
                ),
            },
            {
              slug: 'load-only-what-you-show',
              title: 'Load only what you show',
              load: () =>
                import('../lessons/load-only-what-you-show/load-only-what-you-show').then(
                  (m) => m.LoadOnlyWhatYouShow,
                ),
            },
          ],
        },
        {
          slug: 'transactions',
          title: 'Transactions',
          question: 'What if it fails halfway?',
          lessons: [
            {
              slug: 'all-of-it-or-none-of-it',
              title: 'All of it, or none of it',
              load: () =>
                import('../lessons/all-of-it-or-none-of-it/all-of-it-or-none-of-it').then(
                  (m) => m.AllOfItOrNoneOfIt,
                ),
            },
            {
              slug: 'what-rolls-back',
              title: 'What rolls back?',
              load: () =>
                import('../lessons/what-rolls-back/what-rolls-back').then((m) => m.WhatRollsBack),
            },
            {
              slug: 'where-does-it-begin',
              title: 'Where does it begin?',
              load: () =>
                import('../lessons/where-does-it-begin/where-does-it-begin').then(
                  (m) => m.WhereDoesItBegin,
                ),
            },
            {
              slug: 'two-people-edit-the-same-row',
              title: 'Two people edit the same row',
              load: () =>
                import('../lessons/two-people-edit-the-same-row/two-people-edit-the-same-row').then(
                  (m) => m.TwoPeopleEditTheSameRow,
                ),
            },
          ],
        },
      ],
    },
    {
      title: 'The API',
      topics: [
        {
          slug: 'api-design',
          title: 'API design',
          question: 'Can somebody use it without asking you?',
          lessons: [
            {
              slug: 'names-for-resources',
              title: 'Names for resources',
              load: () =>
                import('../lessons/names-for-resources/names-for-resources').then(
                  (m) => m.NamesForResources,
                ),
            },
            {
              slug: 'one-page-at-a-time',
              title: 'One page at a time',
              load: () =>
                import('../lessons/one-page-at-a-time/one-page-at-a-time').then(
                  (m) => m.OnePageAtATime,
                ),
            },
            {
              slug: 'change-it-without-breaking-it',
              title: 'Change it without breaking it',
              load: () =>
                import('../lessons/change-it-without-breaking-it/change-it-without-breaking-it').then(
                  (m) => m.ChangeItWithoutBreakingIt,
                ),
            },
            {
              slug: 'document-it-from-the-code',
              title: 'Document it from the code',
              load: () =>
                import('../lessons/document-it-from-the-code/document-it-from-the-code').then(
                  (m) => m.DocumentItFromTheCode,
                ),
            },
          ],
        },
        {
          slug: 'security',
          title: 'Security',
          question: 'Who may do this?',
          lessons: [
            {
              slug: 'every-request-passes-a-filter',
              title: 'Every request passes a filter',
              load: () =>
                import('../lessons/every-request-passes-a-filter/every-request-passes-a-filter').then(
                  (m) => m.EveryRequestPassesAFilter,
                ),
            },
            {
              slug: 'passwords-you-cannot-read-back',
              title: 'Passwords you cannot read back',
              load: () =>
                import('../lessons/passwords-you-cannot-read-back/passwords-you-cannot-read-back').then(
                  (m) => m.PasswordsYouCannotReadBack,
                ),
            },
            {
              slug: 'sign-in-with-a-session',
              title: 'Sign in with a session',
              load: () =>
                import('../lessons/sign-in-with-a-session/sign-in-with-a-session').then(
                  (m) => m.SignInWithASession,
                ),
            },
            {
              slug: 'only-the-owner-may-edit',
              title: 'Only the owner may edit',
              load: () =>
                import('../lessons/only-the-owner-may-edit/only-the-owner-may-edit').then(
                  (m) => m.OnlyTheOwnerMayEdit,
                ),
            },
            {
              slug: 'let-the-browser-in',
              title: 'Let the browser in',
              load: () =>
                import('../lessons/let-the-browser-in/let-the-browser-in').then(
                  (m) => m.LetTheBrowserIn,
                ),
            },
          ],
        },
        {
          slug: 'other-services',
          title: 'Other services',
          question: 'What if the other side is slow?',
          lessons: [
            {
              slug: 'call-another-api',
              title: 'Call another API',
              load: () =>
                import('../lessons/call-another-api/call-another-api').then(
                  (m) => m.CallAnotherApi,
                ),
            },
            {
              slug: 'set-a-limit-on-waiting',
              title: 'Set a limit on waiting',
              load: () =>
                import('../lessons/set-a-limit-on-waiting/set-a-limit-on-waiting').then(
                  (m) => m.SetALimitOnWaiting,
                ),
            },
            {
              slug: 'try-again-carefully',
              title: 'Try again, carefully',
              load: () =>
                import('../lessons/try-again-carefully/try-again-carefully').then(
                  (m) => m.TryAgainCarefully,
                ),
            },
          ],
        },
      ],
    },
    {
      title: 'The team',
      topics: [
        {
          slug: 'best-practices',
          title: 'Best practices',
          question: 'Where does this class go?',
          lessons: [
            {
              slug: 'a-package-for-each-feature',
              title: 'A package for each feature',
              load: () =>
                import('../lessons/a-package-for-each-feature/a-package-for-each-feature').then(
                  (m) => m.APackageForEachFeature,
                ),
            },
            {
              slug: 'names-that-explain-themselves',
              title: 'Names that explain themselves',
              load: () =>
                import('../lessons/names-that-explain-themselves/names-that-explain-themselves').then(
                  (m) => m.NamesThatExplainThemselves,
                ),
            },
            {
              slug: 'what-may-call-what',
              title: 'What may call what?',
              load: () =>
                import('../lessons/what-may-call-what/what-may-call-what').then(
                  (m) => m.WhatMayCallWhat,
                ),
            },
            {
              slug: 'log-what-helps',
              title: 'Log what helps',
              load: () =>
                import('../lessons/log-what-helps/log-what-helps').then((m) => m.LogWhatHelps),
            },
          ],
        },
        {
          slug: 'tests-you-trust',
          title: 'Tests you trust',
          question: 'Does it work with the real database?',
          lessons: [
            {
              slug: 'start-only-the-part-you-test',
              title: 'Start only the part you test',
              load: () =>
                import('../lessons/start-only-the-part-you-test/start-only-the-part-you-test').then(
                  (m) => m.StartOnlyThePartYouTest,
                ),
            },
            {
              slug: 'a-real-database-in-a-test',
              title: 'A real database in a test',
              load: () =>
                import('../lessons/a-real-database-in-a-test/a-real-database-in-a-test').then(
                  (m) => m.ARealDatabaseInATest,
                ),
            },
            {
              slug: 'test-who-may-enter',
              title: 'Test who may enter',
              load: () =>
                import('../lessons/test-who-may-enter/test-who-may-enter').then(
                  (m) => m.TestWhoMayEnter,
                ),
            },
            {
              slug: 'data-for-one-test-only',
              title: 'Data for one test only',
              load: () =>
                import('../lessons/data-for-one-test-only/data-for-one-test-only').then(
                  (m) => m.DataForOneTestOnly,
                ),
            },
          ],
        },
        {
          slug: 'ready-to-run',
          title: 'Ready to run',
          question: 'Does it run anywhere else?',
          lessons: [
            {
              slug: 'one-file-that-runs',
              title: 'One file that runs',
              load: () =>
                import('../lessons/one-file-that-runs/one-file-that-runs').then(
                  (m) => m.OneFileThatRuns,
                ),
            },
            {
              slug: 'put-it-in-a-container',
              title: 'Put it in a container',
              load: () =>
                import('../lessons/put-it-in-a-container/put-it-in-a-container').then(
                  (m) => m.PutItInAContainer,
                ),
            },
            {
              slug: 'is-it-healthy',
              title: 'Is it healthy?',
              load: () =>
                import('../lessons/is-it-healthy/is-it-healthy').then((m) => m.IsItHealthy),
            },
            {
              slug: 'stop-without-losing-work',
              title: 'Stop without losing work',
              load: () =>
                import('../lessons/stop-without-losing-work/stop-without-losing-work').then(
                  (m) => m.StopWithoutLosingWork,
                ),
            },
          ],
        },
      ],
    },
  ],
  finalProject: {
    slug: 'consolidation-project',
    title: 'Final project',
    question: 'One application that needs all nine topics',
    lessons: [],
  },
};

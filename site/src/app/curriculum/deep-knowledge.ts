import { Level } from './level';

export const DEEP_KNOWLEDGE: Level = {
  slug: 'deep-knowledge',
  title: 'Deep knowledge',
  summary: 'You ship Spring applications and want to know why they do what they do.',
  groups: [
    {
      title: 'The container',
      topics: [
        {
          slug: 'beans',
          title: 'Beans and scopes',
          question: 'How many objects are there?',
          lessons: [
            {
              slug: 'how-many-objects',
              title: 'One bean, how many objects?',
              load: () =>
                import('../lessons/how-many-objects/how-many-objects').then(
                  (m) => m.HowManyObjects,
                ),
            },
            {
              slug: 'born-used-destroyed',
              title: 'Born, used, destroyed',
              load: () =>
                import('../lessons/born-used-destroyed/born-used-destroyed').then(
                  (m) => m.BornUsedDestroyed,
                ),
            },
            {
              slug: 'two-beans-of-one-type',
              title: 'Two beans of one type',
              load: () =>
                import('../lessons/two-beans-of-one-type/two-beans-of-one-type').then(
                  (m) => m.TwoBeansOfOneType,
                ),
            },
            {
              slug: 'beans-that-need-each-other',
              title: 'Beans that need each other',
              load: () =>
                import('../lessons/beans-that-need-each-other/beans-that-need-each-other').then(
                  (m) => m.BeansThatNeedEachOther,
                ),
            },
            {
              slug: 'a-fresh-object-every-time',
              title: 'A fresh object every time',
              load: () =>
                import('../lessons/a-fresh-object-every-time/a-fresh-object-every-time').then(
                  (m) => m.AFreshObjectEveryTime,
                ),
            },
          ],
        },
        {
          slug: 'auto-configuration',
          title: 'Auto-configuration',
          question: 'Where did this bean come from?',
          lessons: [
            {
              slug: 'why-is-this-bean-here',
              title: 'Why is this bean here?',
              load: () =>
                import('../lessons/why-is-this-bean-here/why-is-this-bean-here').then(
                  (m) => m.WhyIsThisBeanHere,
                ),
            },
            {
              slug: 'your-bean-wins',
              title: 'Your bean wins',
              load: () =>
                import('../lessons/your-bean-wins/your-bean-wins').then((m) => m.YourBeanWins),
            },
            {
              slug: 'which-setting-wins',
              title: 'Which setting wins?',
              load: () =>
                import('../lessons/which-setting-wins/which-setting-wins').then(
                  (m) => m.WhichSettingWins,
                ),
            },
            {
              slug: 'write-your-own-starter',
              title: 'Write your own starter',
              load: () =>
                import('../lessons/write-your-own-starter/write-your-own-starter').then(
                  (m) => m.WriteYourOwnStarter,
                ),
            },
          ],
        },
        {
          slug: 'proxies',
          title: 'Proxies',
          question: 'Is this really your object?',
          lessons: [
            {
              slug: 'the-call-that-skips-the-transaction',
              title: 'The call that skips the transaction',
              load: () =>
                import('../lessons/the-call-that-skips-the-transaction/the-call-that-skips-the-transaction').then(
                  (m) => m.TheCallThatSkipsTheTransaction,
                ),
            },
            {
              slug: 'what-is-wrapped-around-your-bean',
              title: 'What is wrapped around your bean?',
              load: () =>
                import('../lessons/what-is-wrapped-around-your-bean/what-is-wrapped-around-your-bean').then(
                  (m) => m.WhatIsWrappedAroundYourBean,
                ),
            },
            {
              slug: 'write-your-own-aspect',
              title: 'Write your own aspect',
              load: () =>
                import('../lessons/write-your-own-aspect/write-your-own-aspect').then(
                  (m) => m.WriteYourOwnAspect,
                ),
            },
            {
              slug: 'what-a-proxy-cannot-touch',
              title: 'What a proxy cannot touch',
              load: () =>
                import('../lessons/what-a-proxy-cannot-touch/what-a-proxy-cannot-touch').then(
                  (m) => m.WhatAProxyCannotTouch,
                ),
            },
          ],
        },
      ],
    },
    {
      title: 'Work in flight',
      topics: [
        {
          slug: 'persistence-context',
          title: 'Persistence context',
          question: 'When is the SQL sent?',
          lessons: [
            {
              slug: 'saved-without-save',
              title: 'Saved without save',
              load: () =>
                import('../lessons/saved-without-save/saved-without-save').then(
                  (m) => m.SavedWithoutSave,
                ),
            },
            {
              slug: 'one-row-one-object',
              title: 'One row, one object',
              load: () =>
                import('../lessons/one-row-one-object/one-row-one-object').then(
                  (m) => m.OneRowOneObject,
                ),
            },
            {
              slug: 'loaded-too-late',
              title: 'Loaded too late',
              load: () =>
                import('../lessons/loaded-too-late/loaded-too-late').then((m) => m.LoadedTooLate),
            },
            {
              slug: 'thousands-of-rows',
              title: 'Thousands of rows',
              load: () =>
                import('../lessons/thousands-of-rows/thousands-of-rows').then(
                  (m) => m.ThousandsOfRows,
                ),
            },
          ],
        },
        {
          slug: 'transactions-in-depth',
          title: 'Transactions in depth',
          question: 'Which transaction am I in?',
          lessons: [
            {
              slug: 'a-transaction-inside-another',
              title: 'A transaction inside another',
              load: () =>
                import('../lessons/a-transaction-inside-another/a-transaction-inside-another').then(
                  (m) => m.ATransactionInsideAnother,
                ),
            },
            {
              slug: 'what-can-another-transaction-see',
              title: 'What can another transaction see?',
              load: () =>
                import('../lessons/what-can-another-transaction-see/what-can-another-transaction-see').then(
                  (m) => m.WhatCanAnotherTransactionSee,
                ),
            },
            {
              slug: 'who-waits-for-whom',
              title: 'Who waits for whom?',
              load: () =>
                import('../lessons/who-waits-for-whom/who-waits-for-whom').then(
                  (m) => m.WhoWaitsForWhom,
                ),
            },
            {
              slug: 'after-the-commit',
              title: 'After the commit',
              load: () =>
                import('../lessons/after-the-commit/after-the-commit').then(
                  (m) => m.AfterTheCommit,
                ),
            },
          ],
        },
        {
          slug: 'concurrency',
          title: 'Concurrency',
          question: 'Which thread runs this?',
          lessons: [
            {
              slug: 'one-bean-many-threads',
              title: 'One bean, many threads',
              load: () =>
                import('../lessons/one-bean-many-threads/one-bean-many-threads').then(
                  (m) => m.OneBeanManyThreads,
                ),
            },
            {
              slug: 'threads-that-cost-little',
              title: 'Threads that cost little',
              load: () =>
                import('../lessons/threads-that-cost-little/threads-that-cost-little').then(
                  (m) => m.ThreadsThatCostLittle,
                ),
            },
            {
              slug: 'run-it-later',
              title: 'Run it later',
              load: () => import('../lessons/run-it-later/run-it-later').then((m) => m.RunItLater),
            },
            {
              slug: 'it-ran-twice',
              title: 'It ran twice',
              load: () => import('../lessons/it-ran-twice/it-ran-twice').then((m) => m.ItRanTwice),
            },
          ],
        },
      ],
    },
    {
      title: 'In production',
      topics: [
        {
          slug: 'security-in-depth',
          title: 'Security in depth',
          question: 'What does each filter decide?',
          lessons: [
            {
              slug: 'the-filter-chain-step-by-step',
              title: 'The filter chain, step by step',
              load: () =>
                import('../lessons/the-filter-chain-step-by-step/the-filter-chain-step-by-step').then(
                  (m) => m.TheFilterChainStepByStep,
                ),
            },
            {
              slug: 'what-a-token-proves',
              title: 'What a token proves',
              load: () =>
                import('../lessons/what-a-token-proves/what-a-token-proves').then(
                  (m) => m.WhatATokenProves,
                ),
            },
            {
              slug: 'sign-in-with-somebody-else',
              title: 'Sign in with somebody else',
              load: () =>
                import('../lessons/sign-in-with-somebody-else/sign-in-with-somebody-else').then(
                  (m) => m.SignInWithSomebodyElse,
                ),
            },
            {
              slug: 'why-csrf-exists',
              title: 'Why CSRF exists',
              load: () =>
                import('../lessons/why-csrf-exists/why-csrf-exists').then((m) => m.WhyCsrfExists),
            },
          ],
        },
        {
          slug: 'events-and-caches',
          title: 'Events and caches',
          question: 'What if it is old, or comes twice?',
          lessons: [
            {
              slug: 'tell-the-others',
              title: 'Tell the others',
              load: () =>
                import('../lessons/tell-the-others/tell-the-others').then((m) => m.TellTheOthers),
            },
            {
              slug: 'remember-the-answer',
              title: 'Remember the answer',
              load: () =>
                import('../lessons/remember-the-answer/remember-the-answer').then(
                  (m) => m.RememberTheAnswer,
                ),
            },
            {
              slug: 'the-same-message-twice',
              title: 'The same message twice',
              load: () =>
                import('../lessons/the-same-message-twice/the-same-message-twice').then(
                  (m) => m.TheSameMessageTwice,
                ),
            },
            {
              slug: 'save-and-send-together',
              title: 'Save and send together',
              load: () =>
                import('../lessons/save-and-send-together/save-and-send-together').then(
                  (m) => m.SaveAndSendTogether,
                ),
            },
          ],
        },
        {
          slug: 'performance',
          title: 'Performance',
          question: 'What is slow, and how do you know?',
          lessons: [
            {
              slug: 'find-what-is-slow-first',
              title: 'Find what is slow first',
              load: () =>
                import('../lessons/find-what-is-slow-first/find-what-is-slow-first').then(
                  (m) => m.FindWhatIsSlowFirst,
                ),
            },
            {
              slug: 'how-many-connections',
              title: 'How many connections?',
              load: () =>
                import('../lessons/how-many-connections/how-many-connections').then(
                  (m) => m.HowManyConnections,
                ),
            },
            {
              slug: 'follow-one-request',
              title: 'Follow one request',
              load: () =>
                import('../lessons/follow-one-request/follow-one-request').then(
                  (m) => m.FollowOneRequest,
                ),
            },
            {
              slug: 'start-faster',
              title: 'Start faster',
              load: () => import('../lessons/start-faster/start-faster').then((m) => m.StartFaster),
            },
          ],
        },
      ],
    },
  ],
  finalProject: {
    slug: 'deep-knowledge-project',
    title: 'Final project',
    question: 'One application that needs all nine topics',
    lessons: [],
  },
};

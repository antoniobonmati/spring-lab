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
            },
            {
              slug: 'your-bean-wins',
              title: 'Your bean wins',
            },
            {
              slug: 'which-setting-wins',
              title: 'Which setting wins?',
            },
            {
              slug: 'write-your-own-starter',
              title: 'Write your own starter',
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
            },
            {
              slug: 'what-is-wrapped-around-your-bean',
              title: 'What is wrapped around your bean?',
            },
            {
              slug: 'write-your-own-aspect',
              title: 'Write your own aspect',
            },
            {
              slug: 'what-a-proxy-cannot-touch',
              title: 'What a proxy cannot touch',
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
            },
            {
              slug: 'one-row-one-object',
              title: 'One row, one object',
            },
            {
              slug: 'loaded-too-late',
              title: 'Loaded too late',
            },
            {
              slug: 'thousands-of-rows',
              title: 'Thousands of rows',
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
            },
            {
              slug: 'what-can-another-transaction-see',
              title: 'What can another transaction see?',
            },
            {
              slug: 'who-waits-for-whom',
              title: 'Who waits for whom?',
            },
            {
              slug: 'after-the-commit',
              title: 'After the commit',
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
            },
            {
              slug: 'threads-that-cost-little',
              title: 'Threads that cost little',
            },
            {
              slug: 'run-it-later',
              title: 'Run it later',
            },
            {
              slug: 'it-ran-twice',
              title: 'It ran twice',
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
            },
            {
              slug: 'what-a-token-proves',
              title: 'What a token proves',
            },
            {
              slug: 'sign-in-with-somebody-else',
              title: 'Sign in with somebody else',
            },
            {
              slug: 'why-csrf-exists',
              title: 'Why CSRF exists',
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
            },
            {
              slug: 'remember-the-answer',
              title: 'Remember the answer',
            },
            {
              slug: 'the-same-message-twice',
              title: 'The same message twice',
            },
            {
              slug: 'save-and-send-together',
              title: 'Save and send together',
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
            },
            {
              slug: 'how-many-connections',
              title: 'How many connections?',
            },
            {
              slug: 'follow-one-request',
              title: 'Follow one request',
            },
            {
              slug: 'start-faster',
              title: 'Start faster',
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

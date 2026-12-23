import { Level } from './level';

export const FIRST_STEPS: Level = {
  slug: 'first-steps',
  title: 'First steps',
  summary: 'You know basic Java. Build your first API, save its data and test it.',
  groups: [
    {
      title: 'What answers',
      topics: [
        {
          slug: 'first-application',
          title: 'Your first application',
          question: 'What starts when you press run?',
          lessons: [
            {
              slug: 'create-and-run-your-first-application',
              title: 'Create and run your first application',
              load: () =>
                import('../lessons/create-and-run-your-first-application/create-and-run-your-first-application').then(
                  (m) => m.CreateAndRunYourFirstApplication,
                ),
            },
            {
              slug: 'what-did-the-starter-bring',
              title: 'What did the starter bring?',
              load: () =>
                import('../lessons/what-did-the-starter-bring/what-did-the-starter-bring').then(
                  (m) => m.WhatDidTheStarterBring,
                ),
            },
            {
              slug: 'read-the-startup-log',
              title: 'Read the startup log',
              load: () =>
                import('../lessons/read-the-startup-log/read-the-startup-log').then(
                  (m) => m.ReadTheStartupLog,
                ),
            },
            {
              slug: 'one-class-one-job',
              title: 'One class, one job',
              load: () =>
                import('../lessons/one-class-one-job/one-class-one-job').then(
                  (m) => m.OneClassOneJob,
                ),
            },
          ],
        },
        {
          slug: 'first-beans',
          title: 'First beans',
          question: 'Who creates your objects?',
          lessons: [
            {
              slug: 'let-spring-create-it',
              title: 'Let Spring create it',
              load: () =>
                import('../lessons/let-spring-create-it/let-spring-create-it').then(
                  (m) => m.LetSpringCreateIt,
                ),
            },
            {
              slug: 'ask-for-it-in-the-constructor',
              title: 'Ask for it in the constructor',
              load: () =>
                import('../lessons/ask-for-it-in-the-constructor/ask-for-it-in-the-constructor').then(
                  (m) => m.AskForItInTheConstructor,
                ),
            },
            {
              slug: 'where-does-spring-look',
              title: 'Where does Spring look?',
              load: () =>
                import('../lessons/where-does-spring-look/where-does-spring-look').then(
                  (m) => m.WhereDoesSpringLook,
                ),
            },
            {
              slug: 'why-not-just-use-new',
              title: 'Why not just use new?',
              load: () =>
                import('../lessons/why-not-just-use-new/why-not-just-use-new').then(
                  (m) => m.WhyNotJustUseNew,
                ),
            },
          ],
        },
        {
          slug: 'first-endpoints',
          title: 'First endpoints',
          question: 'How does a URL reach a method?',
          lessons: [
            {
              slug: 'answer-a-get',
              title: 'Answer a GET',
              load: () => import('../lessons/answer-a-get/answer-a-get').then((m) => m.AnswerAGet),
            },
            {
              slug: 'a-value-from-the-path',
              title: 'A value from the path',
              load: () =>
                import('../lessons/a-value-from-the-path/a-value-from-the-path').then(
                  (m) => m.AValueFromThePath,
                ),
            },
            {
              slug: 'filter-with-the-query',
              title: 'Filter with the query',
              load: () =>
                import('../lessons/filter-with-the-query/filter-with-the-query').then(
                  (m) => m.FilterWithTheQuery,
                ),
            },
            {
              slug: 'receive-json',
              title: 'Receive JSON',
              load: () => import('../lessons/receive-json/receive-json').then((m) => m.ReceiveJson),
            },
            {
              slug: 'object-in-json-out',
              title: 'Object in, JSON out',
              load: () =>
                import('../lessons/object-in-json-out/object-in-json-out').then(
                  (m) => m.ObjectInJsonOut,
                ),
            },
          ],
        },
      ],
    },
    {
      title: 'What can go wrong',
      topics: [
        {
          slug: 'validation',
          title: 'Check the input',
          question: 'What if the request makes no sense?',
          lessons: [
            {
              slug: 'reject-an-empty-name',
              title: 'Reject an empty name',
              load: () =>
                import('../lessons/reject-an-empty-name/reject-an-empty-name').then(
                  (m) => m.RejectAnEmptyName,
                ),
            },
            {
              slug: 'rules-that-fit-the-field',
              title: 'Rules that fit the field',
              load: () =>
                import('../lessons/rules-that-fit-the-field/rules-that-fit-the-field').then(
                  (m) => m.RulesThatFitTheField,
                ),
            },
            {
              slug: 'say-what-was-wrong',
              title: 'Say what was wrong',
              load: () =>
                import('../lessons/say-what-was-wrong/say-what-was-wrong').then(
                  (m) => m.SayWhatWasWrong,
                ),
            },
          ],
        },
        {
          slug: 'status-codes',
          title: 'Status codes',
          question: 'What should a failure look like?',
          lessons: [
            {
              slug: 'created-not-just-ok',
              title: 'Created, not just OK',
              load: () =>
                import('../lessons/created-not-just-ok/created-not-just-ok').then(
                  (m) => m.CreatedNotJustOk,
                ),
            },
            {
              slug: 'it-is-not-there',
              title: 'It is not there',
              load: () =>
                import('../lessons/it-is-not-there/it-is-not-there').then((m) => m.ItIsNotThere),
            },
            {
              slug: 'one-place-for-errors',
              title: 'One place for errors',
              load: () =>
                import('../lessons/one-place-for-errors/one-place-for-errors').then(
                  (m) => m.OnePlaceForErrors,
                ),
            },
          ],
        },
        {
          slug: 'settings',
          title: 'Settings',
          question: 'How does it change without changing the code?',
          lessons: [
            {
              slug: 'move-it-to-a-settings-file',
              title: 'Move it to a settings file',
              load: () =>
                import('../lessons/move-it-to-a-settings-file/move-it-to-a-settings-file').then(
                  (m) => m.MoveItToASettingsFile,
                ),
            },
            {
              slug: 'group-settings-in-a-record',
              title: 'Group settings in a record',
              load: () =>
                import('../lessons/group-settings-in-a-record/group-settings-in-a-record').then(
                  (m) => m.GroupSettingsInARecord,
                ),
            },
            {
              slug: 'one-profile-for-each-place',
              title: 'One profile for each place',
              load: () =>
                import('../lessons/one-profile-for-each-place/one-profile-for-each-place').then(
                  (m) => m.OneProfileForEachPlace,
                ),
            },
            {
              slug: 'where-secrets-do-not-go',
              title: 'Where secrets do not go',
              load: () =>
                import('../lessons/where-secrets-do-not-go/where-secrets-do-not-go').then(
                  (m) => m.WhereSecretsDoNotGo,
                ),
            },
          ],
        },
      ],
    },
    {
      title: 'What stays',
      topics: [
        {
          slug: 'first-database',
          title: 'First database',
          question: 'Where does the data go when it stops?',
          lessons: [
            {
              slug: 'save-your-first-row',
              title: 'Save your first row',
              load: () =>
                import('../lessons/save-your-first-row/save-your-first-row').then(
                  (m) => m.SaveYourFirstRow,
                ),
            },
            {
              slug: 'find-it-again',
              title: 'Find it again',
              load: () =>
                import('../lessons/find-it-again/find-it-again').then((m) => m.FindItAgain),
            },
            {
              slug: 'ask-with-a-method-name',
              title: 'Ask with a method name',
              load: () =>
                import('../lessons/ask-with-a-method-name/ask-with-a-method-name').then(
                  (m) => m.AskWithAMethodName,
                ),
            },
            {
              slug: 'change-it-delete-it',
              title: 'Change it, delete it',
              load: () =>
                import('../lessons/change-it-delete-it/change-it-delete-it').then(
                  (m) => m.ChangeItDeleteIt,
                ),
            },
          ],
        },
        {
          slug: 'layers',
          title: 'Layers',
          question: 'Which class does what?',
          lessons: [
            {
              slug: 'controller-service-repository',
              title: 'Controller, service, repository',
              load: () =>
                import('../lessons/controller-service-repository/controller-service-repository').then(
                  (m) => m.ControllerServiceRepository,
                ),
            },
            {
              slug: 'what-does-the-api-show',
              title: 'What does the API show?',
              load: () =>
                import('../lessons/what-does-the-api-show/what-does-the-api-show').then(
                  (m) => m.WhatDoesTheApiShow,
                ),
            },
            {
              slug: 'where-does-the-rule-go',
              title: 'Where does the rule go?',
              load: () =>
                import('../lessons/where-does-the-rule-go/where-does-the-rule-go').then(
                  (m) => m.WhereDoesTheRuleGo,
                ),
            },
          ],
        },
        {
          slug: 'first-tests',
          title: 'First tests',
          question: 'How do you know it works?',
          lessons: [
            {
              slug: 'test-a-plain-class',
              title: 'Test a plain class',
              load: () =>
                import('../lessons/test-a-plain-class/test-a-plain-class').then(
                  (m) => m.TestAPlainClass,
                ),
            },
            {
              slug: 'test-an-endpoint',
              title: 'Test an endpoint',
              load: () =>
                import('../lessons/test-an-endpoint/test-an-endpoint').then(
                  (m) => m.TestAnEndpoint,
                ),
            },
            {
              slug: 'test-with-a-fake',
              title: 'Test with a fake',
              load: () =>
                import('../lessons/test-with-a-fake/test-with-a-fake').then((m) => m.TestWithAFake),
            },
          ],
        },
      ],
    },
  ],
  finalProject: {
    slug: 'first-steps-project',
    title: 'Final project',
    question: 'One application that needs all nine topics',
    lessons: [],
  },
};

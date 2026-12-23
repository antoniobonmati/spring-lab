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
            },
            {
              slug: 'ask-for-it-in-the-constructor',
              title: 'Ask for it in the constructor',
            },
            {
              slug: 'where-does-spring-look',
              title: 'Where does Spring look?',
            },
            {
              slug: 'why-not-just-use-new',
              title: 'Why not just use new?',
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
            },
            {
              slug: 'a-value-from-the-path',
              title: 'A value from the path',
            },
            {
              slug: 'filter-with-the-query',
              title: 'Filter with the query',
            },
            {
              slug: 'receive-json',
              title: 'Receive JSON',
            },
            {
              slug: 'object-in-json-out',
              title: 'Object in, JSON out',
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
            },
            {
              slug: 'rules-that-fit-the-field',
              title: 'Rules that fit the field',
            },
            {
              slug: 'say-what-was-wrong',
              title: 'Say what was wrong',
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
            },
            {
              slug: 'it-is-not-there',
              title: 'It is not there',
            },
            {
              slug: 'one-place-for-errors',
              title: 'One place for errors',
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
            },
            {
              slug: 'group-settings-in-a-record',
              title: 'Group settings in a record',
            },
            {
              slug: 'one-profile-for-each-place',
              title: 'One profile for each place',
            },
            {
              slug: 'where-secrets-do-not-go',
              title: 'Where secrets do not go',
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
            },
            {
              slug: 'find-it-again',
              title: 'Find it again',
            },
            {
              slug: 'ask-with-a-method-name',
              title: 'Ask with a method name',
            },
            {
              slug: 'change-it-delete-it',
              title: 'Change it, delete it',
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
            },
            {
              slug: 'what-does-the-api-show',
              title: 'What does the API show?',
            },
            {
              slug: 'where-does-the-rule-go',
              title: 'Where does the rule go?',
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
            },
            {
              slug: 'test-an-endpoint',
              title: 'Test an endpoint',
            },
            {
              slug: 'test-with-a-fake',
              title: 'Test with a fake',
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

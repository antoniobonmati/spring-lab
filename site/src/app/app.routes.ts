import { Type } from '@angular/core';
import { CanMatchFn, ResolveFn, Route, Routes } from '@angular/router';
import { findLesson, findLevel } from './curriculum';

const notFound: Route = {
  title: 'Page not found · Spring Lab',
  loadComponent: () => import('./not-found-page').then((m) => m.NotFoundPage),
};

const levelExists: CanMatchFn = (_route, [, level]) => !!findLevel(level?.path ?? '');

const levelTitle: ResolveFn<string> = ({ params }) =>
  `${findLevel(params['level'])?.title} · Spring Lab`;

// Unless the lesson is written, the lesson route does not match and "**" answers.
const lessonIsWritten: CanMatchFn = (_route, [, topic, lesson]) =>
  !!findLesson(topic?.path ?? '', lesson?.path ?? '');

const lessonTitle: ResolveFn<string> = ({ params }) =>
  `${findLesson(params['topic'], params['lesson'])?.lesson.title} · Spring Lab`;

const lessonBody: ResolveFn<Type<unknown> | undefined> = ({ params }) =>
  findLesson(params['topic'], params['lesson'])?.load();

export const routes: Routes = [
  {
    path: '',
    title: 'Spring Lab',
    loadComponent: () => import('./home/home-page').then((m) => m.HomePage),
  },
  {
    path: 'learn/:level',
    canMatch: [levelExists],
    title: levelTitle,
    loadComponent: () => import('./level/level-page').then((m) => m.LevelPage),
  },
  {
    path: 'learn/:topic/:lesson',
    canMatch: [lessonIsWritten],
    title: lessonTitle,
    resolve: { body: lessonBody },
    loadComponent: () => import('./lesson/lesson-page').then((m) => m.LessonPage),
  },
  // "404" gets prerendered to a file that a static host can serve for unknown URLs.
  { ...notFound, path: '404' },
  { ...notFound, path: '**' },
];

import { Component } from '@angular/core';
import type { Level } from './curriculum/level';
import { openingLesson, syllabusProgress } from './syllabus-progress';

const load = () => Promise.resolve(Component);
const written = (slug: string) => ({ slug, title: slug, load });
const unwritten = (slug: string) => ({ slug, title: slug });
const topic = (slug: string, ...lessons: { slug: string; title: string }[]) => ({
  slug,
  title: slug,
  question: '?',
  lessons,
});
const level = (slug: string, ...topics: ReturnType<typeof topic>[]): Level => ({
  slug,
  title: slug,
  summary: slug,
  groups: [{ title: 'Group', topics }],
  finalProject: topic(`${slug}-project`),
});

// A small registry of its own: writing lessons in the site never changes these tests.
const levels = [
  level('low', topic('start', written('a'), unwritten('b'), written('c'))),
  level('high', topic('middle', written('d')), topic('end', written('e'), unwritten('f'))),
];

const after = (...done: string[]) => {
  const { next, ...counts } = syllabusProgress(levels, (slug) => done.includes(slug));
  return { ...counts, next: next && `${next.topic.slug}/${next.lesson.slug}` };
};

describe('syllabusProgress', () => {
  it.each([
    { rule: 'starts at the first written lesson', done: [], next: 'start/a' },
    { rule: 'skips a lesson that is not written', done: ['a'], next: 'start/c' },
    { rule: 'goes on into the next level', done: ['c'], next: 'middle/d' },
    { rule: 'follows the latest done in the syllabus', done: ['d', 'a'], next: 'end/e' },
    { rule: 'skips done lessons', done: ['a', 'c'], next: 'middle/d' },
    { rule: 'wraps to the first not done', done: ['e'], next: 'start/a' },
    { rule: 'wraps past the done ones', done: ['a', 'e'], next: 'start/c' },
    { rule: 'has nothing left', done: ['a', 'c', 'd', 'e'], next: undefined },
  ])('$rule: $done', ({ done, next }) => {
    expect(after(...done)).toEqual({ done: done.length, total: 6, next });
  });

  it('counts only the lessons of the registry', () => {
    expect(after('gone', 'start')).toEqual({ done: 0, total: 6, next: 'start/a' });
    expect(after('gone', 'a')).toEqual({ done: 1, total: 6, next: 'start/c' });
  });
});

describe('openingLesson', () => {
  const opens = (lessons: ReturnType<typeof topic>, ...done: string[]) =>
    openingLesson(lessons, (slug) => done.includes(slug))?.slug;
  const mixed = topic('mixed', unwritten('x'), written('y'), written('z'));

  it('is the first written lesson that is not done, or the first written one', () => {
    expect(opens(mixed)).toBe('y');
    expect(opens(mixed, 'y')).toBe('z');
    expect(opens(mixed, 'y', 'z')).toBe('y');
  });

  it('is nothing when the topic has no written lesson', () => {
    expect(opens(topic('empty', unwritten('x')))).toBeUndefined();
  });
});

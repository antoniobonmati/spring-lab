import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { TopicLeaf } from './topic-leaf';

const load = () => Promise.resolve(Component);
// Its own topic, so that writing lessons never changes this test.
const topic = {
  slug: 'topic',
  title: 'A topic',
  question: 'Why?',
  lessons: [
    { slug: 'unwritten', title: 'Unwritten' },
    { slug: 'first', title: 'First', load },
    { slug: 'second', title: 'Second', load },
  ],
};

describe('TopicLeaf', () => {
  afterEach(() => localStorage.clear());

  it.each([
    { done: [], opens: 'first', count: 0 },
    { done: ['first'], opens: 'second', count: 1 },
    { done: ['second'], opens: 'first', count: 1 },
    { done: ['first', 'second'], opens: 'first', count: 2 },
  ])('with $done done it opens $opens', async ({ done, opens, count }) => {
    localStorage.setItem('spring-lab:done', JSON.stringify(done));
    TestBed.configureTestingModule({ providers: [provideRouter([])] });
    const fixture = TestBed.createComponent(TopicLeaf);
    fixture.componentRef.setInput('topic', topic);
    await fixture.whenStable();
    const host: HTMLElement = fixture.nativeElement;

    expect(host.querySelector('a')?.getAttribute('href')).toBe(`/learn/topic/${opens}`);
    expect(host.querySelector('em')?.textContent?.trim()).toBe(`${count} of 3 lessons done`);
  });
});

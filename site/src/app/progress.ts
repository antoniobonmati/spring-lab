import { afterNextRender, DOCUMENT, inject, Service, signal } from '@angular/core';

const KEY = 'spring-lab:done';

/** The lessons the visitor has run, remembered in this browser. */
@Service()
export class Progress {
  private readonly document = inject(DOCUMENT);
  private readonly done = signal<ReadonlySet<string>>(new Set());

  constructor() {
    // Read after the first render: the prerendered page knows nothing about this visitor, and
    // the first client render has to match it. afterNextRender never runs on the server.
    afterNextRender(() => this.done.update((done) => new Set([...done, ...this.saved()])));
  }

  /** A property, so it can be passed to the functions in syllabus-progress.ts. */
  readonly isDone = (slug: string): boolean => this.done().has(slug);

  complete(slug: string): void {
    this.done.update((done) => new Set([...done, ...this.saved(), slug]));
    try {
      this.document.defaultView?.localStorage.setItem(KEY, JSON.stringify([...this.done()]));
    } catch {
      // Storage is blocked or full: progress lasts for this visit only.
    }
  }

  private saved(): string[] {
    try {
      const value: unknown = JSON.parse(
        this.document.defaultView?.localStorage.getItem(KEY) ?? '[]',
      );
      return Array.isArray(value) ? value.filter((slug) => typeof slug === 'string') : [];
    } catch {
      // Storage is blocked, or holds something else.
      return [];
    }
  }
}

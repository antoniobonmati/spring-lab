import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Change = keyof typeof recording.runs;
type Paging = keyof typeof recording.runs.published;

const CHANGES: readonly SettingOption<Change>[] = [
  { value: 'published', label: 'publishes a new post' },
  { value: 'deleted', label: 'deletes Post 5, which you saw' },
];

const PAGINGS: readonly SettingOption<Paging>[] = [
  { value: 'number', label: 'its number: ?page=1' },
  { value: 'after', label: 'the last post you got: ?before=4' },
];

const CODE: Record<Paging, { readonly code: string; readonly mark: string }> = {
  number: { code: recording.byNumber, mark: 'posts.findAllBy(page)' },
  after: { code: recording.after, mark: 'posts.findFirst3ByIdLessThanOrderByIdDesc(before)' },
};

const OUTCOMES = ['A post comes again', 'A post is skipped', 'Nothing'] as const;
type Outcome = (typeof OUTCOMES)[number];

const FACTS: Record<Outcome, string> = {
  'A post comes again': 'a post comes again',
  'A post is skipped': 'a post is skipped',
  Nothing: 'nothing goes wrong',
};

const AFTER =
  'You asked for the posts older than Post 4, not for a place in the list. Posts that come or go above it change nothing.';

const EXPLANATIONS: Record<Change, Record<Paging, string>> = {
  published: {
    number:
      'Page 1 means “skip the first three”. The new post went to the top, so every post moved one place down. Post 4 slid from page 1 into page 2.',
    after: AFTER,
  },
  deleted: {
    number:
      'Page 1 means “skip the first three”. Without Post 5, every post below it moved one place up. Post 3 is now among the three that are skipped, so you never see it.',
    after: AFTER,
  },
};

@Component({
  selector: 'app-one-page-at-a-time',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './one-page-at-a-time.html',
  styleUrls: ['../../lesson/lesson.css', './one-page-at-a-time.css'],
})
export class OnePageAtATime {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly recording = recording;
  protected readonly changes = CHANGES;
  protected readonly pagings = PAGINGS;
  protected readonly outcomes = OUTCOMES;

  protected readonly change = signal<Change>('published');
  protected readonly paging = signal<Paging>('number');
  protected readonly guess = signal<Outcome | null>(null);
  /** What the visitor predicted for the run they are looking at. */
  protected readonly predicted = signal<Outcome | null>(null);

  private readonly recorded = computed(() => recording.runs[this.change()][this.paging()]);
  protected readonly code = computed(() => CODE[this.paging()]);
  protected readonly explanation = computed(() => EXPLANATIONS[this.change()][this.paging()]);
  protected readonly run = computed(() => (this.predicted() === null ? null : this.recorded()));
  protected readonly request = computed(() => this.recorded().second);

  /** Every post, newest first, with where it showed up. Before the run, only page 1 is known. */
  protected readonly posts = computed(() => {
    const { page1, page2, now } = this.recorded();
    const run = this.run();
    const newest = page1[0];
    const ids = [...new Set([...now, ...page1])]
      .filter((id) => run || id <= newest)
      .sort((a, b) => b - a);
    return ids.map((id) => {
      const first = page1.includes(id);
      const second = !!run && page2.includes(id);
      let seen = '';
      if (first && second) seen = 'page 1 and page 2';
      else if (run && !now.includes(id)) seen = 'page 1, then deleted';
      else if (first) seen = 'page 1';
      else if (second) seen = 'page 2';
      else if (id > newest) seen = 'new';
      else if (run && id > Math.min(...page2)) seen = 'skipped';
      return { id, seen };
    });
  });

  private readonly outcome = computed<Outcome>(() => {
    const { page1, page2 } = this.recorded();
    if (page2.some((id) => page1.includes(id))) return 'A post comes again';
    return this.posts().some((post) => post.seen === 'skipped') ? 'A post is skipped' : 'Nothing';
  });

  protected readonly verdict = computed(() => {
    const predicted = this.predicted();
    if (!predicted) return '';
    const outcome = this.outcome();
    return predicted === outcome
      ? `Right: ${FACTS[outcome]}.`
      : `You said “${predicted}”. ${FACTS[outcome].replace(/^./, (c) => c.toUpperCase())}.`;
  });

  protected choose(change: Change, paging: Paging): void {
    this.change.set(change);
    this.paging.set(paging);
    this.guess.set(null);
    this.predicted.set(null);
  }

  protected replay(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.predicted.set(guess);
    this.progress.complete(this.slug());
  }
}

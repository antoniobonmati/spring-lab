import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Way = keyof typeof recording.runs;

const WAYS: readonly SettingOption<Way>[] = [
  { value: 'entities', label: 'a method that returns entities' },
  { value: 'lazyBody', label: 'the same, with the body marked LAZY' },
  { value: 'records', label: 'a method that returns a record' },
];

const CODE: Record<Way, { readonly code: string; readonly mark: string }> = {
  entities: { code: recording.fromEntities, mark: 'map(Article::getTitle)' },
  lazyBody: { code: recording.lazyArticle, mark: '@Basic(fetch = FetchType.LAZY)' },
  records: { code: recording.repository, mark: 'List<ArticleTitle>' },
};

const OUTCOMES = ['Only the titles', 'Every body too'] as const;
type Outcome = (typeof OUTCOMES)[number];

const EXPLANATIONS: Record<Way, string> = {
  entities:
    'An entity is a whole row. Your code only calls getTitle(), but the query is sent before Java runs that line, so it selects every column.',
  lazyBody:
    'The mark changed nothing: the same SQL, and the same bodies. For a single column, LAZY is only a hint, and here Hibernate ignores it.',
  records:
    'The method says it returns a record, so Spring Data selects only its components. The bodies never leave the database.',
};

function outcomeOf(way: Way): Outcome {
  return recording.runs[way].columns.some((column) => column.name === 'body')
    ? 'Every body too'
    : 'Only the titles';
}

@Component({
  selector: 'app-load-only-what-you-show',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './load-only-what-you-show.html',
  styleUrls: ['../../lesson/lesson.css', './load-only-what-you-show.css'],
})
export class LoadOnlyWhatYouShow {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly recording = recording;
  protected readonly ways = WAYS;
  protected readonly outcomes = OUTCOMES;

  protected readonly way = signal<Way>('entities');
  protected readonly guess = signal<Outcome | null>(null);
  /** What the visitor predicted for the run they are looking at. */
  protected readonly predicted = signal<Outcome | null>(null);

  protected readonly code = computed(() => CODE[this.way()]);
  protected readonly explanation = computed(() => EXPLANATIONS[this.way()]);
  protected readonly run = computed(() =>
    this.predicted() === null ? null : recording.runs[this.way()],
  );

  /** Every column of the table, with how much of it the database sent. */
  protected readonly columns = computed(() => {
    const run = this.run();
    const all = recording.runs.entities.columns;
    const most = Math.max(...all.map((column) => column.characters));
    return ['id', 'title', 'body'].map((name) => {
      const sent = run?.columns.find((column) => column.name === name)?.characters;
      return {
        name,
        share: sent === undefined ? 0 : (100 * sent) / most,
        text: !run
          ? '?'
          : sent === undefined
            ? 'not read'
            : `${sent.toLocaleString('en-US')} characters`,
      };
    });
  });

  protected readonly verdict = computed(() => {
    const predicted = this.predicted();
    if (!predicted) return '';
    const outcome = outcomeOf(this.way());
    const fact =
      outcome === 'Every body too'
        ? 'the database sent every body too'
        : 'the database sent no body';
    return predicted === outcome
      ? `Right: ${fact}.`
      : `You said “${predicted}”. ${fact[0].toUpperCase()}${fact.slice(1)}.`;
  });

  protected choose(way: Way): void {
    this.way.set(way);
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

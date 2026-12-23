import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Loading = keyof typeof recording.runs;

const LOADINGS: readonly SettingOption<Loading>[] = [
  { value: 'lazy', label: 'findAll, the customer is LAZY' },
  { value: 'eager', label: 'findAll, the customer is EAGER' },
  { value: 'batch', label: 'LAZY, with a batch size of 100' },
  { value: 'join', label: 'a query with join fetch' },
];

const CODE: Record<Loading, { readonly code: string; readonly mark: string }> = {
  lazy: { code: recording.findAll, mark: 'order.getCustomer()' },
  eager: { code: recording.eagerOrder, mark: '@ManyToOne' },
  batch: { code: recording.batch, mark: 'default_batch_fetch_size=100' },
  join: { code: recording.repository, mark: 'join fetch o.customer' },
};

const EXPLANATIONS: Record<Loading, string> = {
  lazy: 'One query reads the orders. Then each getName() needs a customer that is not there yet: one more for every order. This is called N+1, and nothing in the Java looks like a loop of queries.',
  eager:
    'EAGER says when the customers are loaded, not how. findAll reads the orders first, then Hibernate fetches each missing customer on its own, before you even ask. Same 101 queries.',
  batch:
    'Hibernate still loads lazily, but when it needs one customer it fetches up to 100 of the waiting ones in one go. One setting, no query to write, and two queries.',
  join: 'The query asks the database to join the two tables, so every order arrives with its customer. You choose this for the one list that needs it; other code that loads orders is not changed.',
};

const queries = (count: number) => `${count} ${count === 1 ? 'query' : 'queries'}`;

@Component({
  selector: 'app-one-query-or-a-hundred',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './one-query-or-a-hundred.html',
  styleUrls: ['../../lesson/lesson.css', './one-query-or-a-hundred.css'],
})
export class OneQueryOrAHundred {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly recording = recording;
  protected readonly loadings = LOADINGS;
  protected readonly counts = [1, 2, 101] as const;

  protected readonly loading = signal<Loading>('lazy');
  protected readonly guess = signal<number | null>(null);
  /** What the visitor predicted for the run they are looking at. */
  protected readonly predicted = signal<number | null>(null);

  protected readonly code = computed(() => CODE[this.loading()]);
  protected readonly explanation = computed(() => EXPLANATIONS[this.loading()]);
  protected readonly run = computed(() =>
    this.predicted() === null ? null : recording.runs[this.loading()],
  );

  protected readonly total = computed(() => {
    const run = this.run();
    return run ? queries(run.queries) : '? queries';
  });

  /** One entry for each query sent: which of the run's statements it was. */
  protected readonly squares = computed(() =>
    (this.run()?.statements ?? []).flatMap((statement, index) =>
      Array.from({ length: statement.times }, () => index),
    ),
  );

  protected readonly verdict = computed(() => {
    const run = this.run();
    if (!run) return '';
    return this.predicted() === run.queries
      ? `Right: ${queries(run.queries)}.`
      : `You said ${this.predicted()}. It sent ${queries(run.queries)}.`;
  });

  protected choose(loading: Loading): void {
    this.loading.set(loading);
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

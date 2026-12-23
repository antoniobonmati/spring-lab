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
  { value: 'BY_ID', label: 'findById again' },
  { value: 'BY_QUERY', label: 'a JPQL query by id' },
  { value: 'BY_PRICE', label: 'findByPrice(12)' },
  { value: 'REFRESH', label: 'entities.refresh(first)' },
];

const EXPLANATIONS: Record<Way, string> = {
  BY_ID:
    'findById looked in the persistence context first, found product 1 and returned it. No SQL at all.',
  BY_QUERY:
    'A query always goes to the database, and the row it got back said 12. Hibernate saw that it already held product 1, kept the object it had, and dropped the new values.',
  BY_PRICE:
    'The database chose the row because it costs 12. Hibernate then handed you the object it already had, which says 10. The result does not match your own query.',
  REFRESH:
    'refresh is you asking Hibernate to write the row over the object. It reads the row again, and now the same object says 12.',
};

// The line of the method that reads the second time, and the repository method it calls.
const MARKS: Record<Way, { method: string; repository: string }> = {
  BY_ID: { method: 'case BY_ID -> products.findById(id).orElseThrow();', repository: '' },
  BY_QUERY: {
    method: 'case BY_QUERY -> products.queryById(id);',
    repository: '@Query("select p from Product p where p.id = :id")',
  },
  BY_PRICE: {
    method: 'case BY_PRICE -> products.findByPrice(12).getFirst();',
    repository: 'List<Product> findByPrice(int price);',
  },
  REFRESH: { method: 'entities.refresh(first);', repository: '' },
};

/** The statements sent after the other transaction had committed. */
function secondRead(events: readonly { kind: string; text: string }[]): string[] {
  const other = events.findIndex((event) => event.kind === 'meanwhile');
  return events
    .slice(other + 1)
    .filter((event) => event.kind === 'sql')
    .map((event) => event.text);
}

interface Result {
  readonly guess: number;
  readonly again: number;
  readonly explanation: string;
}

@Component({
  selector: 'app-one-row-one-object',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './one-row-one-object.html',
  styleUrls: ['../../lesson/lesson.css', './one-row-one-object.css'],
})
export class OneRowOneObject {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly choices = [10, 12];
  protected readonly ways = WAYS;
  protected readonly springBoot = recording.springBoot;
  protected readonly pricesCode = recording.prices;
  protected readonly repositoryCode = recording.repository;
  protected readonly productCode = recording.product;
  protected readonly raiserCode = recording.raiser;
  protected readonly checkCode = recording.check;
  protected readonly runnerCode = recording.runner;

  protected readonly way = signal<Way>('BY_ID');
  protected readonly guess = signal<number | null>(null);
  protected readonly result = signal<Result | null>(null);

  protected readonly marks = computed(() => MARKS[this.way()]);
  // What the run showed, or nothing before it.
  protected readonly seen = computed(() => this.result() && recording.runs[this.way()]);
  protected readonly sent = computed(() => secondRead(this.seen()?.events ?? []));

  protected choose(way: Way): void {
    this.way.set(way);
    this.guess.set(null);
    this.result.set(null);
  }

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.result.set({
      guess,
      again: recording.runs[this.way()].seen.again,
      explanation: EXPLANATIONS[this.way()],
    });
    this.progress.complete(this.slug());
  }
}

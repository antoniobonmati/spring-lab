import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Eviction = keyof typeof recording.runs;
type Step = (typeof recording.runs)[Eviction]['steps'][number];

const EVICTIONS: readonly SettingOption<Eviction>[] = [
  { value: 'atOnce', label: 'when change() returns', note: 'the default' },
  { value: 'afterCommit', label: 'after the commit' },
];

const EXPLANATIONS: Record<Eviction, string> = {
  atOnce:
    'The eviction happened while the sale was still open. The customer in between found the cache empty, read the database, which still showed 10 to everyone but the sale, and cached it. Nothing evicts it again, and this cache never expires anything: 10 is the price until the next change or a restart.',
  afterCommit:
    'With the transaction-aware cache manager the eviction waited for the commit. The customer in between was told 10 from the cache, which was still true. The commit emptied the cache, and the next customer read 8.',
};

function what({ who, what, answer, queries }: Step): string {
  if (who === 'shop') return 'The price is cached';
  if (who === 'customer') {
    return `Customer asks, told ${answer} from the ${queries ? 'database' : 'cache'}`;
  }
  return what === 'changed' ? 'Sale: change() returns' : 'Sale: commits';
}

interface Result {
  readonly guess: number;
  readonly price: number;
  readonly explanation: string;
}

@Component({
  selector: 'app-remember-the-answer',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './remember-the-answer.html',
  styleUrls: ['../../lesson/lesson.css', './remember-the-answer.css'],
})
export class RememberTheAnswer {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly choices = [8, 10];
  protected readonly evictions = EVICTIONS;
  protected readonly springBoot = recording.springBoot;
  protected readonly pricesCode = recording.prices;
  protected readonly saleCode = recording.sale;
  protected readonly appCode = recording.app;
  protected readonly afterCommitCode = recording.afterCommit;
  protected readonly runnerCode = recording.runner;

  protected readonly eviction = signal<Eviction>('atOnce');
  protected readonly guess = signal<number | null>(null);
  protected readonly result = signal<Result | null>(null);

  // What the run showed, or nothing before it.
  protected readonly moments = computed(() =>
    this.result()
      ? recording.runs[this.eviction()].steps.map((step) => ({
          who: step.who,
          what: what(step),
          cache: step.cache || 'empty',
          stale: step.cache > 0 && step.cache !== step.table,
          table: step.table,
        }))
      : [],
  );

  protected choose(eviction: Eviction): void {
    this.eviction.set(eviction);
    this.guess.set(null);
    this.result.set(null);
  }

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.result.set({
      guess,
      price: recording.runs[this.eviction()].steps.at(-1)!.answer,
      explanation: EXPLANATIONS[this.eviction()],
    });
    this.progress.complete(this.slug());
  }
}

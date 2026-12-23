import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Outside = keyof typeof recording.runs;
type Kind = 'aspect' | 'cache' | 'transaction' | 'method';

const OUTSIDE: readonly SettingOption<Outside>[] = [
  { value: 'cache', label: 'the cache 10, the transaction 20' },
  { value: 'transaction', label: 'the cache 20, the transaction 10' },
];

const EXPLANATIONS: Record<Outside, string> = {
  cache:
    'One proxy runs a list, outermost first: your aspect, the cache, the transaction. On the second call the cache answers, and nothing below it runs. No transaction, no connection.',
  transaction:
    'The list is the same, in another order. The transaction is outside the cache, so it begins before anybody looks in the cache. The second call takes a connection from the pool to do nothing with it.',
};

// The advice classes Spring puts in the chain. ExposeInvocationInterceptor only helps aspects.
const LAYERS: Record<string, Kind> = {
  AspectJAroundAdvice: 'aspect',
  CacheInterceptor: 'cache',
  TransactionInterceptor: 'transaction',
};

const TITLES: Record<Kind, string> = {
  aspect: 'your aspect',
  cache: 'the cache',
  transaction: 'the transaction',
  method: 'your method',
};

/** What a layer did during one call, from the lines logged during it. */
function did(kind: Kind, lines: readonly string[]): string {
  const has = (start: string) => lines.some((line) => line.startsWith(start));
  switch (kind) {
    case 'aspect':
      return 'logs before and after';
    case 'cache':
      return has('Cache entry')
        ? 'finds it and answers'
        : has('No cache entry')
          ? 'finds nothing, asks inside'
          : '';
    case 'transaction':
      return has('Creating new transaction') ? 'begins and commits' : '';
    case 'method':
      return has('your method runs') ? 'runs' : '';
  }
}

interface Result {
  readonly guess: number;
  readonly begun: number;
  readonly explanation: string;
}

@Component({
  selector: 'app-what-is-wrapped-around-your-bean',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './what-is-wrapped-around-your-bean.html',
  styleUrls: ['../../lesson/lesson.css', './what-is-wrapped-around-your-bean.css'],
})
export class WhatIsWrappedAroundYourBean {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly choices = [0, 1, 2];
  protected readonly orders = OUTSIDE;
  protected readonly springBoot = recording.springBoot;
  protected readonly serviceCode = recording.service;
  protected readonly aspectCode = recording.aspect;
  protected readonly appCode = recording.app;
  protected readonly cacheCode = recording.cache;
  protected readonly runnerCode = recording.runner;

  protected readonly outside = signal<Outside>('transaction');
  protected readonly guess = signal<number | null>(null);
  protected readonly result = signal<Result | null>(null);

  protected readonly orderCode = computed(() => recording[this.outside()]);
  // What the run showed, or nothing before it.
  protected readonly seen = computed(() => this.result() && recording.runs[this.outside()]);
  protected readonly log = computed(() =>
    this.seen()
      ?.calls.map((lines, call) => [`call ${call + 1}`, ...lines].join('\n  '))
      .join('\n'),
  );

  // Both calls with their layers, outermost first. A layer that was not reached did nothing.
  protected readonly calls = computed(() => {
    const seen = this.seen();
    if (!seen) return [];
    const kinds: Kind[] = [
      ...seen.chain.flatMap((advice) => (advice in LAYERS ? [LAYERS[advice]] : [])),
      'method',
    ];
    return seen.calls.map((lines, call) => ({
      name: call === 0 ? 'First call' : 'Second call',
      layers: kinds.map((kind, depth) => ({
        kind,
        depth,
        title: TITLES[kind],
        did: did(kind, lines),
      })),
    }));
  });

  protected choose(outside: Outside): void {
    this.outside.set(outside);
    this.guess.set(null);
    this.result.set(null);
  }

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    const begun = recording.runs[this.outside()].calls
      .flat()
      .filter((line) => line.startsWith('Creating new transaction')).length;
    this.result.set({ guess, begun, explanation: EXPLANATIONS[this.outside()] });
    this.progress.complete(this.slug());
  }
}

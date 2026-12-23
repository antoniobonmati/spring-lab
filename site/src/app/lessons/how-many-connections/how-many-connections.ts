import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Shop = keyof typeof recording.runs;

const SHOPS: readonly SettingOption<Shop>[] = [
  { value: 'openInView', label: 'open-in-view on', note: 'the default' },
  { value: 'closed', label: 'open-in-view off' },
  { value: 'inside', label: 'open-in-view off, the courier called in the transaction' },
];

const EXPLANATIONS: Record<Shop, string> = {
  openInView:
    'The transaction ended, but with open-in-view the persistence context lives until the answer is written, and Spring has told Hibernate to keep the connection as long as the context lives. Two requests with nothing to do in the database hold the whole pool, and one quick query waits behind the courier.',
  closed:
    'With open-in-view off, the persistence context ends with the transaction, and the connection went back to the pool before the courier was called. The stock was answered while both quotes were still waiting.',
  inside:
    'Here the transaction itself is still running while the courier is called, and a transaction keeps its connection until it ends. Turning open-in-view off cannot help: call the courier outside.',
};

const QUOTES = ['/quotes/coffee', '/quotes/tea'];

interface Result {
  readonly guess: number;
  readonly free: number;
  readonly explanation: string;
}

@Component({
  selector: 'app-how-many-connections',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './how-many-connections.html',
  styleUrls: ['../../lesson/lesson.css', './how-many-connections.css'],
})
export class HowManyConnections {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly choices = [0, 1, 2];
  protected readonly shops = SHOPS;
  protected readonly springBoot = recording.springBoot;
  protected readonly catalogCode = recording.catalog;
  protected readonly courierCode = recording.courier;
  protected readonly controllerCode = recording.controller;
  protected readonly quotesCode = recording.quotes;
  protected readonly productCode = recording.product;
  protected readonly repositoryCode = recording.repository;
  protected readonly readThenAskCode = recording.readThenAsk;
  protected readonly buildPropertiesCode = recording.buildProperties;

  protected readonly shop = signal<Shop>('openInView');
  protected readonly guess = signal<number | null>(null);
  protected readonly result = signal<Result | null>(null);

  protected readonly serviceCode = computed(() =>
    this.shop() === 'inside' ? recording.askInTransaction : recording.readThenAsk,
  );
  protected readonly serviceMark = computed(() =>
    this.shop() === 'inside' ? '@Transactional(readOnly = true)' : 'courier.days(item)',
  );
  protected readonly propertiesCode = computed(() =>
    this.shop() === 'openInView' ? recording.properties : recording.offProperties,
  );
  // The pool and the three requests, unknown until they are run.
  protected readonly seen = computed(() => {
    const run = this.result() ? recording.runs[this.shop()] : null;
    const slots = Array.from({ length: recording.runs.openInView.size }, (_, slot) => ({
      text: !run ? '?' : slot < run.held ? `held by ${QUOTES[slot]}` : 'free',
      held: run ? slot < run.held : null,
    }));
    const stock = run?.stockAnsweredFirst
      ? 'answered before the courier'
      : 'waiting for a connection';
    const requests = [...QUOTES, '/stock/coffee'].map((path, index) => ({
      path,
      state: !run ? '?' : index < QUOTES.length ? 'waiting for the courier' : stock,
      stuck: run !== null && index === QUOTES.length && !run.stockAnsweredFirst,
    }));
    return { slots, requests };
  });

  protected choose(shop: Shop): void {
    this.shop.set(shop);
    this.guess.set(null);
    this.result.set(null);
  }

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    const run = recording.runs[this.shop()];
    this.result.set({
      guess,
      free: run.size - run.held,
      explanation: EXPLANATIONS[this.shop()],
    });
    this.progress.complete(this.slug());
  }
}

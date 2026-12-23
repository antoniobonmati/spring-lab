import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Returns = keyof typeof recording.runs;

const RETURNS: readonly SettingOption<Returns>[] = [
  { value: 'entities', label: 'the entities' },
  { value: 'records', label: 'records it fills itself' },
];

const EXPLANATIONS: Record<Returns, string> = {
  entities:
    'The timer stopped when list() returned. No customer had been loaded by then: each was fetched when Jackson called getCustomerName() to write the JSON. Your timer reports one query, and the five that list() caused are outside it.',
  records:
    'list() read every name itself, so all six queries run while its timer does. The request does the same work as before: the timer now sees it.',
};

const MARKS: Record<Returns, string> = {
  entities: '@Observed(name = "orders.list")',
  records: 'order.getCustomerName()',
};

const queries = (count: number) => `${count} ${count === 1 ? 'query' : 'queries'}`;

interface Result {
  readonly guess: number;
  readonly inside: number;
  readonly explanation: string;
}

@Component({
  selector: 'app-find-what-is-slow-first',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './find-what-is-slow-first.html',
  styleUrls: ['../../lesson/lesson.css', './find-what-is-slow-first.css'],
})
export class FindWhatIsSlowFirst {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly choices = [1, 5, 6];
  protected readonly returnOptions = RETURNS;
  protected readonly springBoot = recording.springBoot;
  protected readonly orderCode = recording.order;
  protected readonly customerCode = recording.customer;
  protected readonly repositoryCode = recording.repository;
  protected readonly interfaceCode = recording.interface;
  protected readonly recordsCode = recording.records;
  protected readonly controllerCode = recording.controller;
  protected readonly propertiesCode = recording.properties;

  protected readonly returns = signal<Returns>('entities');
  protected readonly guess = signal<number | null>(null);
  protected readonly result = signal<Result | null>(null);

  protected readonly serviceCode = computed(() => recording[this.returns()]);
  protected readonly mark = computed(() => MARKS[this.returns()]);
  // What the run showed, or nothing before it.
  protected readonly seen = computed(() => {
    const run = this.result() ? recording.runs[this.returns()] : null;
    const inService = run?.queries.filter((query) => query.inService) ?? [];
    return {
      inside: inService,
      outside: run?.queries.filter((query) => !query.inService) ?? [],
      serviceTotal: run ? queries(inService.length) : '? queries',
      requestTotal: run ? queries(run.queries.length) : '? queries',
    };
  });

  protected choose(returns: Returns): void {
    this.returns.set(returns);
    this.guess.set(null);
    this.result.set(null);
  }

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.result.set({
      guess,
      inside: recording.runs[this.returns()].queries.filter((query) => query.inService).length,
      explanation: EXPLANATIONS[this.returns()],
    });
    this.progress.complete(this.slug());
  }
}

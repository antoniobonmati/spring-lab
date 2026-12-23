import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Search = keyof typeof recording.runs;
type Rule = 'notFromTheWeb' | 'onlyFromServices';

const SEARCHES: readonly SettingOption<Search>[] = [
  { value: 'direct', label: 'uses the repository itself' },
  { value: 'helper', label: 'goes through a helper class' },
];

const RULES: readonly SettingOption<Rule>[] = [
  { value: 'notFromTheWeb', label: 'the web must not use the data' },
  { value: 'onlyFromServices', label: 'only services may use the data' },
];

const EXPLANATIONS: Record<Search, Record<Rule, string>> = {
  direct: {
    notFromTheWeb:
      'The controller uses the repository itself, which is exactly what the rule forbids. It names each place.',
    onlyFromServices:
      'BookController is not one of the classes allowed to use the data, so every use is listed.',
  },
  helper: {
    notFromTheWeb:
      'The rule forbids one road, from web to data. The new search takes another road, from web to a helper to data. No class in the web touches the data, and drafts are still public.',
    onlyFromServices:
      'This rule says who may use the data, so it does not matter which road somebody took: BookFinder is not a service.',
  },
};

const OUTCOMES = ['It fails', 'It passes'] as const;
type Outcome = (typeof OUTCOMES)[number];

@Component({
  selector: 'app-what-may-call-what',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './what-may-call-what.html',
  styleUrls: ['../../lesson/lesson.css', './what-may-call-what.css'],
})
export class WhatMayCallWhat {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly recording = recording;
  protected readonly searches = SEARCHES;
  protected readonly rules = RULES;
  protected readonly outcomes = OUTCOMES;

  protected readonly search = signal<Search>('direct');
  protected readonly rule = signal<Rule>('notFromTheWeb');
  protected readonly guess = signal<Outcome | null>(null);
  /** What the visitor predicted for the run they are looking at. */
  protected readonly predicted = signal<Outcome | null>(null);

  /** The classes a request passes through on its way to the data. */
  protected readonly chain = computed(() =>
    this.search() === 'direct'
      ? ['BookController', 'BookRepository']
      : ['BookController', 'BookFinder', 'BookRepository'],
  );
  protected readonly run = computed(() => recording.runs[this.search()]);
  protected readonly violations = computed(() =>
    this.predicted() === null ? [] : this.run()[this.rule()],
  );
  protected readonly explanation = computed(() => EXPLANATIONS[this.search()][this.rule()]);

  private readonly outcome = computed<Outcome>(() =>
    this.run()[this.rule()].length ? 'It fails' : 'It passes',
  );
  protected readonly result = computed(() => {
    if (this.predicted() === null) return '?';
    return this.outcome() === 'It fails' ? 'fails' : 'passes';
  });
  protected readonly verdict = computed(() => {
    const predicted = this.predicted();
    if (!predicted) return '';
    const outcome = this.outcome();
    return predicted === outcome
      ? `Right: ${outcome.toLowerCase()}.`
      : `You said “${predicted}”. ${outcome}.`;
  });

  protected chooseSearch(search: Search): void {
    this.search.set(search);
    this.reset();
  }

  protected chooseRule(rule: Rule): void {
    this.rule.set(rule);
    this.reset();
  }

  protected replay(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.predicted.set(guess);
    this.progress.complete(this.slug());
  }

  private reset(): void {
    this.guess.set(null);
    this.predicted.set(null);
  }
}

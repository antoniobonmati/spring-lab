import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Method = keyof typeof recording.runs;

const METHODS: readonly SettingOption<Method>[] = [
  { value: 'unchecked', label: 'an IllegalStateException' },
  { value: 'checked', label: 'its own checked exception' },
  { value: 'rollbackFor', label: 'the same one, named in rollbackFor' },
];

const CODE: Record<Method, { readonly code: string; readonly mark: string }> = {
  unchecked: { code: recording.throwsUnchecked, mark: 'new IllegalStateException(' },
  checked: { code: recording.throwsChecked, mark: 'throw new OutOfStockException(product);' },
  rollbackFor: {
    code: recording.rollsBackForChecked,
    mark: 'rollbackFor = OutOfStockException.class',
  },
};

const OUTCOMES = ['Saved', 'Not saved'] as const;
type Outcome = (typeof OUTCOMES)[number];

const EXPLANATIONS: Record<Method, string> = {
  unchecked:
    'IllegalStateException is a RuntimeException: an unchecked exception. Spring rolls back for those, so the insert is undone.',
  checked:
    'A checked exception does not roll back. Spring commits the order and then lets the exception through, so the client sees an error for an order that is now in the database.',
  rollbackFor:
    'rollbackFor adds your exception to the ones that roll back. The method and the exception are the same as before; only the annotation changed.',
};

// The part of Java's family of exceptions that decides. What each does is proven in runs/.
const FAMILY: readonly { name: string; depth: number; rule: string }[] = [
  { name: 'Throwable', depth: 0, rule: '' },
  { name: 'Error', depth: 1, rule: 'rolls back' },
  { name: 'Exception', depth: 1, rule: 'commits' },
  { name: 'RuntimeException', depth: 2, rule: 'rolls back' },
];

function outcomeOf(method: Method): Outcome {
  return recording.runs[method].orders.length ? 'Saved' : 'Not saved';
}

@Component({
  selector: 'app-what-rolls-back',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './what-rolls-back.html',
  styleUrls: ['../../lesson/lesson.css', './what-rolls-back.css'],
})
export class WhatRollsBack {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly recording = recording;
  protected readonly methods = METHODS;
  protected readonly outcomes = OUTCOMES;

  protected readonly method = signal<Method>('unchecked');
  protected readonly guess = signal<Outcome | null>(null);
  /** What the visitor predicted for the run they are looking at. */
  protected readonly predicted = signal<Outcome | null>(null);

  protected readonly code = computed(() => CODE[this.method()]);
  protected readonly explanation = computed(() => EXPLANATIONS[this.method()]);
  protected readonly run = computed(() =>
    this.predicted() === null ? null : recording.runs[this.method()],
  );

  /**
   * The family, with the thrown class last: it is a child of Exception or of RuntimeException,
   * which close the list. The rules appear with the run.
   */
  protected readonly family = computed(() => {
    const [thrown, parent] = recording.runs[this.method()].thrown;
    const depth = FAMILY.find((row) => row.name === parent)!.depth + 1;
    const rows = FAMILY.map((row) => ({
      ...row,
      rule: this.run() ? row.rule : '',
      thrown: false,
    }));
    return [...rows, { name: thrown, depth, rule: '', thrown: true }];
  });

  protected readonly verdict = computed(() => {
    const predicted = this.predicted();
    if (!predicted) return '';
    const outcome = outcomeOf(this.method());
    const fact = `the order is ${outcome.toLowerCase()}`;
    return predicted === outcome
      ? `Right: ${fact}.`
      : `You said “${predicted}”. The order is ${outcome.toLowerCase()}.`;
  });

  protected choose(method: Method): void {
    this.method.set(method);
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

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
  { value: 'none', label: 'has no @Transactional' },
  { value: 'one', label: 'is @Transactional' },
  { value: 'caught', label: 'is @Transactional, and catches the exception' },
];

const CODE: Record<Method, { readonly code: string; readonly mark: string }> = {
  none: { code: recording.noTransaction, mark: 'throw new IllegalStateException(' },
  one: { code: recording.oneTransaction, mark: '@Transactional' },
  caught: { code: recording.catchesInside, mark: 'catch (IllegalStateException failure)' },
};

const EXPLANATIONS: Record<Method, string> = {
  none: 'Each update was saved on its own, the moment it ran. The exception stopped the method, but nothing could take the first update back. 30 have vanished.',
  one: 'Both updates waited for the method to end. It ended with an exception, so Spring rolled back and Ana’s update never happened.',
  caught:
    'Spring only sees what leaves the method. The catch swallowed the exception, the method returned as usual, and Spring committed the half that was done. The client was even told that it worked.',
};

@Component({
  selector: 'app-all-of-it-or-none-of-it',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './all-of-it-or-none-of-it.html',
  styleUrls: ['../../lesson/lesson.css', './all-of-it-or-none-of-it.css'],
})
export class AllOfItOrNoneOfIt {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly recording = recording;
  protected readonly methods = METHODS;
  protected readonly balances = [70, 100] as const;

  protected readonly method = signal<Method>('none');
  protected readonly guess = signal<number | null>(null);
  /** What the visitor predicted for the run they are looking at. */
  protected readonly predicted = signal<number | null>(null);

  protected readonly code = computed(() => CODE[this.method()]);
  protected readonly explanation = computed(() => EXPLANATIONS[this.method()]);
  protected readonly run = computed(() =>
    this.predicted() === null ? null : recording.runs[this.method()],
  );

  protected readonly accounts = computed(() => this.run()?.accounts ?? recording.before);
  protected readonly total = computed(() =>
    this.accounts().reduce((sum, account) => sum + account.balance, 0),
  );
  protected readonly lost = computed(
    () => this.total() < recording.before.reduce((sum, account) => sum + account.balance, 0),
  );

  private readonly ana = computed(
    () => this.run()?.accounts.find((account) => account.owner === 'Ana')?.balance,
  );

  protected readonly verdict = computed(() => {
    const ana = this.ana();
    if (ana === undefined) return '';
    return this.predicted() === ana
      ? `Right: Ana has ${ana}.`
      : `You said ${this.predicted()}. Ana has ${ana}.`;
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

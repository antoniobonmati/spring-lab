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
type View = keyof (typeof recording.runs)[Method];

const METHODS: readonly SettingOption<Method>[] = [
  { value: 'transactional', label: '@Transactional' },
  { value: 'readOnly', label: '@Transactional(readOnly = true)' },
  { value: 'plain', label: 'not annotated' },
];

const VIEWS: readonly SettingOption<View>[] = [
  { value: 'on', label: 'true', note: 'the default' },
  { value: 'off', label: 'false' },
];

const MANAGED =
  'The entity was managed: Hibernate kept the price it had read. At commit it compared, saw 8 where it had read 10, and sent the UPDATE. Nobody had to call save().';

const EXPLANATIONS: Record<Method, Record<View, string>> = {
  transactional: { on: MANAGED, off: MANAGED },
  readOnly: {
    on: 'readOnly stopped this transaction from flushing, but it did not forget the change. With open-in-view the request keeps one persistence context, so the Product still held 8 when the visit counter committed. That commit flushed it.',
    off: 'The persistence context was made for this transaction, so Hibernate loads its entities read-only and writes nothing. The object said 8, and then it was thrown away.',
  },
  plain: {
    on: 'You had no transaction, but the request kept the Product you changed. The commit of the visit counter flushed everything that had changed: an UPDATE inside a transaction that has nothing to do with prices.',
    off: 'findById ran in a short transaction of its own, and its persistence context closed with it. You changed an object that nothing tracked any more. Nothing was watching.',
  },
};

/** One transaction of the request: what was sent before commit was called, and by the commit. */
interface Transaction {
  readonly name: string;
  readonly during: string[];
  readonly flushed: string[];
}

function transactions(events: readonly { kind: string; text: string }[]): Transaction[] {
  const found: Transaction[] = [];
  let committing = false;
  for (const { kind, text } of events) {
    if (kind === 'begin') {
      found.push({ name: text, during: [], flushed: [] });
      committing = false;
    } else if (kind === 'committing') {
      committing = true;
    } else if (kind === 'sql') {
      const current = found[found.length - 1];
      (committing ? current.flushed : current.during).push(text);
    }
  }
  return found;
}

interface Result {
  readonly guess: number;
  readonly stored: number;
  readonly explanation: string;
}

@Component({
  selector: 'app-saved-without-save',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './saved-without-save.html',
  styleUrls: ['../../lesson/lesson.css', './saved-without-save.css'],
})
export class SavedWithoutSave {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly choices = [10, 8];
  protected readonly methods = METHODS;
  protected readonly views = VIEWS;
  protected readonly springBoot = recording.springBoot;
  protected readonly controllerCode = recording.controller;
  protected readonly visitsCode = recording.visits;
  protected readonly untouchedCode = recording.untouched;
  protected readonly productCode = recording.product;
  protected readonly repositoryCode = recording.repository;

  protected readonly method = signal<Method>('readOnly');
  protected readonly view = signal<View>('on');
  protected readonly guess = signal<number | null>(null);
  protected readonly result = signal<Result | null>(null);

  protected readonly code = computed(() => recording[this.method()]);
  // What the run showed, or nothing before it.
  protected readonly seen = computed(
    () => this.result() && recording.runs[this.method()][this.view()],
  );
  protected readonly transactions = computed(() => transactions(this.seen()?.events ?? []));

  protected chooseMethod(method: Method): void {
    this.method.set(method);
    this.forget();
  }

  protected chooseView(view: View): void {
    this.view.set(view);
    this.forget();
  }

  private forget(): void {
    this.guess.set(null);
    this.result.set(null);
  }

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    const method = this.method();
    const view = this.view();
    this.result.set({
      guess,
      stored: recording.runs[method][view].stored,
      explanation: EXPLANATIONS[method][view],
    });
    this.progress.complete(this.slug());
  }
}

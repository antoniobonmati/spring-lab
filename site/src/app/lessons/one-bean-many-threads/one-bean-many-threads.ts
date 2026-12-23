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
type Step = (typeof recording.runs)[Way]['steps'][number];

const WAYS: readonly SettingOption<Way>[] = [
  { value: 'synchronizedMethod', label: 'synchronized and @Transactional' },
  { value: 'lockAround', label: 'synchronized, with the transaction inside it' },
  { value: 'database', label: '@Transactional, and the update asks for a free seat' },
];

const EXPLANATIONS: Record<Way, string> = {
  synchronizedMethod:
    'synchronized guards the method of your object. The transaction belongs to the proxy around it: it begins before the method and commits after it. In between, the lock is already free. Ben comes in, reads the last committed value, one free seat, and sells it again.',
  lockAround:
    'The lock is taken first, and the transaction begins and commits inside it. Ben cannot read until Ana’s change is committed, and then there is no seat left.',
  database:
    'No thread is held up by Java. The update takes a seat only if one is free. Ben’s update waits for Ana’s commit, sees the row as it is then, and finds nothing to take.',
};

/** What a step says. The free seats of a step are those others saw right after it. */
function words({ does, free }: Step, way: Way): string {
  switch (does) {
    case 'begins':
      return 'begins a transaction';
    case 'reads':
      return `reads: ${free} free`;
    case 'writes':
      return way === 'database' ? 'runs the update: take one if free > 0' : 'writes the new count';
    case 'sells':
      return 'inserts a ticket';
    case 'waits for the row':
      return 'waits for the row Ana has changed';
    case 'waits for the lock':
      return 'waits to enter book()';
    default:
      return does;
  }
}

const yesses = (way: Way) => recording.runs[way].told.filter(Boolean).length;

const fact = (count: number) => (count === 1 ? 'only 1 is told yes' : `${count} are told yes`);

@Component({
  selector: 'app-one-bean-many-threads',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './one-bean-many-threads.html',
  styleUrls: ['../../lesson/lesson.css', './one-bean-many-threads.css'],
})
export class OneBeanManyThreads {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly recording = recording;
  protected readonly ways = WAYS;
  protected readonly counts = [1, 2] as const;

  protected readonly way = signal<Way>('synchronizedMethod');
  protected readonly guess = signal<number | null>(null);
  /** What the visitor predicted for the run they are looking at. */
  protected readonly predicted = signal<number | null>(null);

  protected readonly explanation = computed(() => EXPLANATIONS[this.way()]);
  private readonly run = computed(() =>
    this.predicted() === null ? null : recording.runs[this.way()],
  );
  protected readonly steps = computed(() =>
    (this.run()?.steps ?? []).map((step) => ({
      who: step.who,
      does: words(step, this.way()),
      locked: step.locked,
      waits: step.does.startsWith('waits'),
    })),
  );
  protected readonly told = computed(() => {
    const run = this.run();
    return ['Ana', 'Ben'].map((name, index) => ({
      name,
      answer: run ? (run.told[index] ? 'yes' : 'no') : '?',
    }));
  });
  protected readonly tickets = computed(() => this.run()?.tickets ?? '?');

  protected readonly verdict = computed(() => {
    const predicted = this.predicted();
    if (predicted === null) return '';
    const count = yesses(this.way());
    const said = fact(count);
    return predicted === count
      ? `Right: ${said}.`
      : `You said ${predicted}. ${said.charAt(0).toUpperCase()}${said.slice(1)}.`;
  });

  protected choose(way: Way): void {
    this.way.set(way);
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

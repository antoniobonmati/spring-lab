import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Pool = keyof typeof recording.runs;
type State = 'unknown' | 'running' | 'waiting' | 'refused';

const POOLS: readonly SettingOption<Pool>[] = [
  { value: 'nothing', label: 'nothing about the pool' },
  { value: 'maxSize', label: 'max-size=50' },
  { value: 'maxSizeAndQueue', label: 'max-size=50 and queue-capacity=10' },
];

const EXPLANATIONS: Record<Pool, string> = {
  nothing:
    'Spring Boot’s executor keeps 8 threads and a queue without a limit. The other 92 calls wait in it. The caller was not held up: it went on at once.',
  maxSize:
    'max-size made no difference. The pool adds threads beyond the first 8 only when its queue is full, and this queue is never full.',
  maxSizeAndQueue:
    '8 run, the next 10 fill the queue, and only then the pool grows to 50, so call 19 runs while call 9 still waits. With 50 running and 10 waiting there is no room, and the other 40 throw TaskRejectedException at the caller.',
};

@Component({
  selector: 'app-run-it-later',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './run-it-later.html',
  styleUrls: ['../../lesson/lesson.css', './run-it-later.css'],
})
export class RunItLater {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly recording = recording;
  protected readonly pools = POOLS;
  protected readonly counts = [8, 50, 100] as const;

  protected readonly pool = signal<Pool>('nothing');
  protected readonly guess = signal<number | null>(null);
  /** What the visitor predicted for the run they are looking at. */
  protected readonly predicted = signal<number | null>(null);

  protected readonly properties = computed(
    () => recording.runs[this.pool()].properties || '# nothing about the pool',
  );
  protected readonly explanation = computed(() => EXPLANATIONS[this.pool()]);
  protected readonly run = computed(() =>
    this.predicted() === null ? null : recording.runs[this.pool()],
  );

  /** One cell for each call, in the order the calls were made. */
  protected readonly calls = computed(() => {
    const run = this.run();
    const running = new Set(run?.running);
    const waiting = new Set(run?.waiting);
    return Array.from({ length: recording.calls }, (_, index) => {
      const order = index + 1;
      const state: State = !run
        ? 'unknown'
        : running.has(order)
          ? 'running'
          : waiting.has(order)
            ? 'waiting'
            : 'refused';
      return { order, state };
    });
  });

  protected readonly totals = computed(() => {
    const run = this.run();
    return [
      { state: 'running', name: 'Running', count: run?.running.length },
      { state: 'waiting', name: 'Waiting', count: run?.waiting.length },
      { state: 'refused', name: 'Refused', count: run?.refused.length },
    ];
  });

  protected readonly verdict = computed(() => {
    const predicted = this.predicted();
    const run = this.run();
    if (predicted === null || !run) return '';
    const fact = `${run.running.length} run at the same time`;
    return predicted === run.running.length
      ? `Right: ${fact}.`
      : `You said ${predicted}. In fact ${fact}.`;
  });

  protected choose(pool: Pool): void {
    this.pool.set(pool);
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

import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Waits = keyof typeof recording.runs;
type Threads = keyof (typeof recording.runs)[Waits];

const WAITS: readonly SettingOption<Waits>[] = [
  { value: 'database', label: 'runs a database query' },
  { value: 'service', label: 'calls another service' },
];

const THREADS: readonly SettingOption<Threads>[] = [
  { value: 'virtual', label: 'true: virtual threads' },
  { value: 'platform', label: 'false: platform threads', note: 'the default' },
];

const EXPLANATIONS: Record<Waits, Record<Threads, string>> = {
  database: {
    virtual:
      'Every request got a thread at once, and then needed a connection. The pool has 10. Virtual threads removed the limit of threads, not the limit of connections: the other 290 wait for one of the 10.',
    platform:
      'Two limits in a row. Tomcat has 200 threads, so 100 requests wait for one. Of the 200 that run, 10 get a connection from the pool and 190 wait, each holding its thread.',
  },
  service: {
    virtual:
      'Each request has a virtual thread of its own, and a waiting one holds no operating system thread. Nothing here limits them, so all 300 are at the other service together.',
    platform:
      'Each request holds one of Tomcat’s threads while it waits, and there are 200. The other 100 wait for a thread, though the application is doing nothing but wait.',
  },
};

const MARKS: Record<Waits, string> = {
  database: 'jdbc.sql("select count(*) from orders")',
  service: 'prices.get()',
};

const PLACE: Record<Waits, string> = {
  database: 'Waiting at the database',
  service: 'Waiting at the other service',
};

interface Place {
  readonly kind: 'work' | 'connection' | 'thread';
  readonly name: string;
  readonly count: number | undefined;
}

@Component({
  selector: 'app-threads-that-cost-little',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './threads-that-cost-little.html',
  styleUrls: ['../../lesson/lesson.css', './threads-that-cost-little.css'],
})
export class ThreadsThatCostLittle {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly recording = recording;
  protected readonly waitings = WAITS;
  protected readonly kinds = THREADS;
  protected readonly counts = [10, 200, 300] as const;

  protected readonly waits = signal<Waits>('database');
  protected readonly threads = signal<Threads>('virtual');
  protected readonly guess = signal<number | null>(null);
  /** What the visitor predicted for the run they are looking at. */
  protected readonly predicted = signal<number | null>(null);

  protected readonly mark = computed(() => MARKS[this.waits()]);
  protected readonly explanation = computed(() => EXPLANATIONS[this.waits()][this.threads()]);
  protected readonly run = computed(() =>
    this.predicted() === null ? null : recording.runs[this.waits()][this.threads()],
  );

  /** Where the requests are. Another service needs no database connection. */
  protected readonly places = computed((): Place[] => {
    const run = this.run();
    const connection: Place = {
      kind: 'connection',
      name: 'Waiting for a database connection',
      count: run?.forConnection,
    };
    return [
      { kind: 'work', name: PLACE[this.waits()], count: run?.atWork },
      ...(this.waits() === 'database' ? [connection] : []),
      { kind: 'thread', name: 'Waiting for a thread', count: run?.forThread },
    ];
  });

  protected readonly verdict = computed(() => {
    const predicted = this.predicted();
    const run = this.run();
    if (predicted === null || !run) return '';
    const fact = `${run.atWork} of the ${recording.requests}`;
    return predicted === run.atWork ? `Right: ${fact}.` : `You said ${predicted}. It is ${fact}.`;
  });

  protected chooseWaits(waits: Waits): void {
    this.waits.set(waits);
    this.forget();
  }

  protected chooseThreads(threads: Threads): void {
    this.threads.set(threads);
    this.forget();
  }

  private forget(): void {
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

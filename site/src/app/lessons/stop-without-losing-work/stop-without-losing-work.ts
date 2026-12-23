import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Work = keyof typeof recording.runs;

const WORKS: readonly SettingOption<Work>[] = [
  { value: 'sharedPool', label: 'on Java’s shared pool', note: 'runAsync' },
  { value: 'async', label: 'with @Async', note: 'Spring’s threads' },
  { value: 'inRequest', label: 'in the request itself' },
  { value: 'immediate', label: 'in the request, stopping at once', note: 'shutdown=immediate' },
];

const RIGHT = 'No: it is lost';
const GUESSES = [
  'Yes: Spring Boot waits for it',
  RIGHT,
  'Only after the application starts again',
] as const;
type Guess = (typeof GUESSES)[number];

const EXPLANATIONS: Record<Work, string> = {
  sharedPool:
    'Spring Boot waits for requests, and this one was over: the customer had its answer. The rest of the work was on a pool Spring knows nothing about, so the application ended and took it along.',
  async:
    'The same answer, at the same moment. But now the work runs on a thread pool that is a Spring bean, and while stopping, Spring waits for what that pool is still doing.',
  inRequest:
    'A request that has started is finished before the application ends: Spring Boot’s shutdown is graceful unless you change it. Nothing is lost, but the customer waited for the printer.',
  immediate:
    'With server.shutdown=immediate nothing is waited for. The request is cut off: no receipt, and no answer either.',
};

@Component({
  selector: 'app-stop-without-losing-work',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './stop-without-losing-work.html',
  styleUrls: ['../../lesson/lesson.css', './stop-without-losing-work.css'],
})
export class StopWithoutLosingWork {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly recording = recording;
  protected readonly works = WORKS;
  protected readonly guesses = GUESSES;

  protected readonly guess = signal<Guess | null>(null);
  /** The guess the run answered; null before the first run. */
  protected readonly answered = signal<Guess | null>(null);
  protected readonly work = signal<Work>('sharedPool');

  /** What happened, in order, as the run saw it. */
  protected readonly events = computed(() => {
    const run = recording.runs[this.work()];
    const events: { text: string; kind?: 'stop' | 'kept' | 'lost' }[] = [
      { text: 'Ana sends an order' },
    ];
    if (run.answeredFirst) events.push({ text: `The shop answers ${run.status}` });
    events.push({ text: 'The application is told to stop', kind: 'stop' });
    if (!this.answered()) return [...events, { text: '?' }];

    if (run.waited) {
      events.push({ text: 'It waits for the work' }, { text: 'The printer answers' });
    } else {
      events.push({ text: 'It does not wait' }, { text: 'The application has ended' });
    }
    events.push(
      run.written
        ? { text: 'The receipt is written', kind: 'kept' }
        : { text: 'The receipt is never written', kind: 'lost' },
    );
    if (!run.answeredFirst) {
      events.push({ text: run.status ? `Ana gets ${run.status}` : 'Ana gets no answer' });
    }
    if (run.waited) events.push({ text: 'The application has ended' });
    return events;
  });

  protected readonly controller = computed(() => {
    const work = this.work();
    return recording[work === 'immediate' ? 'inRequest' : work];
  });
  protected readonly mark = computed(() => {
    if (this.work() === 'sharedPool') return 'CompletableFuture.runAsync';
    return this.work() === 'async' ? '@Async' : 'receipts.write(order);';
  });
  protected readonly explanation = computed(() => EXPLANATIONS[this.work()]);

  protected readonly verdict = computed(() =>
    this.answered() === RIGHT
      ? 'Right: on the shared pool it is lost.'
      : `You said “${this.answered()}”. On the shared pool it is lost.`,
  );

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.answered.set(guess);
    this.work.set('sharedPool');
    this.progress.complete(this.slug());
  }
}

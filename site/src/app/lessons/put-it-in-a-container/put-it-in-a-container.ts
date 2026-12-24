import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Line = keyof typeof recording.runs;
type Memory = '512' | '2048';

const LINES: readonly SettingOption<Line>[] = [
  { value: 'plain', label: 'java -jar' },
  { value: 'percentage', label: 'java -XX:MaxRAMPercentage=75' },
];

const MEMORIES: readonly SettingOption<Memory>[] = [
  { value: '512', label: '512 MB' },
  { value: '2048', label: '2 GB' },
];

const GUESSES = ['512 MB', 'About 400 MB', '128 MB'] as const;
/** The heap limit of java -jar in a container of 512 MB. */
const RIGHT = `${recording.runs.plain.find(({ memoryMb }) => memoryMb === 512)!.heapLimitMb} MB`;
type Guess = (typeof GUESSES)[number];

const EXPLANATIONS: Record<Line, string> = {
  plain:
    'Java sees the limit of its container and takes a quarter of it for the heap, unless you say otherwise. The other three quarters are left for Java’s other memory.',
  percentage:
    'MaxRAMPercentage says which part of the container the heap may use. It follows the limit: give the container more, and the heap grows with it.',
};

@Component({
  selector: 'app-put-it-in-a-container',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './put-it-in-a-container.html',
  styleUrls: ['../../lesson/lesson.css', './put-it-in-a-container.css'],
})
export class PutItInAContainer {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly recording = recording;
  protected readonly lines = LINES;
  protected readonly memories = MEMORIES;
  protected readonly guesses = GUESSES;

  protected readonly guess = signal<Guess | null>(null);
  /** The guess the run answered; null before the first run. */
  protected readonly answered = signal<Guess | null>(null);
  protected readonly line = signal<Line>('plain');
  protected readonly memory = signal<Memory>('512');

  protected readonly size = computed(
    () => MEMORIES.find(({ value }) => value === this.memory())!.label,
  );
  /** The heap of the chosen run, in MB; null while it is not known. */
  protected readonly heap = computed(() =>
    this.answered()
      ? recording.runs[this.line()].find(({ memoryMb }) => String(memoryMb) === this.memory())!
          .heapLimitMb
      : null,
  );
  protected readonly share = computed(() => (100 * (this.heap() ?? 0)) / Number(this.memory()));
  protected readonly mark = computed(() =>
    this.line() === 'plain' ? '"-jar", "shop.jar"' : '"-XX:MaxRAMPercentage=75"',
  );
  protected readonly explanation = computed(() => EXPLANATIONS[this.line()]);

  protected readonly verdict = computed(() =>
    this.answered() === RIGHT
      ? `Right: ${RIGHT}.`
      : `You said “${this.answered()}”. The heap may grow to ${RIGHT}.`,
  );

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.answered.set(guess);
    this.line.set('plain');
    this.memory.set('512');
    this.progress.complete(this.slug());
  }
}

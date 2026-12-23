import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Memory = keyof typeof recording.runs;

const MEMORIES: readonly SettingOption<Memory>[] = [
  { value: 'save', label: 'save()s the message id' },
  { value: 'insert', label: 'inserts the id, on conflict do nothing' },
  { value: 'none', label: 'remembers nothing' },
];

const EXPLANATIONS: Record<Memory, string> = {
  save: 'You set the id yourself, so save() does not take the entity for a new one: it selects it and merges. The second time it found the row, had nothing to change, and returned normally. The primary key was never tried, and the points were added again.',
  insert:
    'The id is inserted first, in the same transaction as the points. The second time the key is taken, the insert writes no row and the consumer returns. The message is then marked done.',
  none: 'The queue cannot know the work was done: all it knows is that nobody said so. So it delivers again, as it must, and the points were added again.',
};

const MARKS: Record<Memory, string> = {
  save: 'handled.save(new Handled(message.id()));',
  insert: 'on conflict do nothing',
  none: '@Transactional',
};

interface Result {
  readonly guess: number;
  readonly points: number;
  readonly explanation: string;
}

@Component({
  selector: 'app-the-same-message-twice',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './the-same-message-twice.html',
  styleUrls: ['../../lesson/lesson.css', './the-same-message-twice.css'],
})
export class TheSameMessageTwice {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly choices = [10, 20];
  protected readonly memories = MEMORIES;
  protected readonly springBoot = recording.springBoot;
  protected readonly deliveryCode = recording.delivery;
  protected readonly mailboxCode = recording.mailbox;
  protected readonly schemaCode = recording.schema;
  protected readonly messageCode = recording.message;
  protected readonly interfaceCode = recording.interface;
  protected readonly insertCode = recording.insert;
  protected readonly runnerCode = recording.runner;

  protected readonly memory = signal<Memory>('save');
  protected readonly guess = signal<number | null>(null);
  protected readonly result = signal<Result | null>(null);

  protected readonly consumerCode = computed(() => recording[this.memory()]);
  protected readonly mark = computed(() => MARKS[this.memory()]);
  // The two deliveries, empty until they are run.
  protected readonly deliveries = computed(() => {
    const seen = this.result() ? recording.runs[this.memory()].deliveries : null;
    return ['First delivery', 'Second delivery'].map((title, index) => ({
      title,
      statements: seen?.[index].statements ?? [],
      finished: seen?.[index].finished,
      points: seen?.[index].points ?? '?',
    }));
  });

  protected choose(memory: Memory): void {
    this.memory.set(memory);
    this.guess.set(null);
    this.result.set(null);
  }

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.result.set({
      guess,
      points: recording.runs[this.memory()].deliveries.at(-1)!.points,
      explanation: EXPLANATIONS[this.memory()],
    });
    this.progress.complete(this.slug());
  }
}

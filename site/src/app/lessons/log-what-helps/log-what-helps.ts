import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Controller = keyof typeof recording.runs;

const CONTROLLERS: readonly SettingOption<Controller>[] = [
  { value: 'messageOnly', label: 'catches the failure and logs its message' },
  { value: 'orderAndException', label: 'catches it and logs the order and the exception' },
  { value: 'catchesNothing', label: 'catches nothing' },
];

const EXPLANATIONS: Record<Controller, string> = {
  messageOnly:
    'getMessage() is one sentence, written where the exception was made. The cause, the stack trace and the order are gone, and since you caught the exception, nothing else records them. This is worse than doing nothing.',
  orderAndException:
    'The order is in the sentence, and the exception is the last argument, without a {} of its own. The whole trace is written, down to the “Caused by” that says why.',
  catchesNothing:
    'Tomcat, the web server inside, logs an exception nobody handled, with its first cause: why and where. It does not know which order you were paying. Only your own line can say that.',
};

@Component({
  selector: 'app-log-what-helps',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './log-what-helps.html',
  styleUrls: ['../../lesson/lesson.css', './log-what-helps.css'],
})
export class LogWhatHelps {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly recording = recording;
  protected readonly controllers = CONTROLLERS;
  protected readonly counts = [0, 1, 2, 3] as const;

  protected readonly controller = signal<Controller>('messageOnly');
  protected readonly guess = signal<number | null>(null);
  /** What the visitor predicted for the run they are looking at. */
  protected readonly predicted = signal<number | null>(null);

  protected readonly log = computed(() =>
    this.predicted() === null ? [] : recording.runs[this.controller()].log,
  );
  protected readonly explanation = computed(() => EXPLANATIONS[this.controller()]);

  /** The three things somebody needs, and whether this log has them. */
  protected readonly facts = computed(() => {
    const { order, reason, place } = recording.runs[this.controller()];
    return [
      { name: 'Which order', found: order },
      { name: 'Why', found: reason },
      { name: 'The line that failed', found: place },
    ].map(({ name, found }) => ({ name, found: this.predicted() === null ? null : found }));
  });

  protected readonly verdict = computed(() => {
    const predicted = this.predicted();
    if (predicted === null) return '';
    const found = this.facts().filter((fact) => fact.found).length;
    return predicted === found
      ? `Right: ${found} of the 3.`
      : `You said ${predicted}. You can find ${found} of the 3.`;
  });

  protected choose(controller: Controller): void {
    this.controller.set(controller);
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

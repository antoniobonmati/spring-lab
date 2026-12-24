import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

const GUESSES = ['Hello!', 'Good morning!', 'An error'] as const;
/** What /hello answered after the file was saved. */
const RIGHT = recording.saved;
type Guess = (typeof GUESSES)[number];

type Restart = 'again' | 'argument' | 'deleted';

const RESTARTS: readonly SettingOption<Restart>[] = [
  { value: 'again', label: 'Just start it' },
  { value: 'argument', label: `Start it with ${recording.argument}` },
  { value: 'deleted', label: 'Delete the line, then start it' },
];

@Component({
  selector: 'app-move-it-to-a-settings-file',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './move-it-to-a-settings-file.html',
  styleUrls: ['../../lesson/lesson.css', './move-it-to-a-settings-file.css'],
})
export class MoveItToASettingsFile {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly guesses = GUESSES;
  protected readonly right = RIGHT;
  protected readonly springBoot = recording.springBoot;
  protected readonly restarts = RESTARTS;
  protected readonly firstFile = recording.first;
  protected readonly changedFile = recording.changed;
  protected readonly started = recording.started;
  protected readonly controllerCode = recording.controller;
  protected readonly solutionPropertiesCode = recording.solutionProperties;
  protected readonly solutionCode = recording.solution;

  protected readonly guess = signal<Guess | null>(null);
  /** The guess the run answered; null before the first run. */
  protected readonly answered = signal<Guess | null>(null);
  protected readonly restart = signal<Restart>('again');

  protected readonly saved = computed(() => (this.answered() ? recording.saved : '?'));
  /** The second start, as chosen: what you type, and what comes of it. */
  protected readonly second = computed(() => {
    const restart = this.restart();
    const deleted = restart === 'deleted';
    return {
      argument: restart === 'argument' ? recording.argument : '',
      deleted,
      answer: !this.answered()
        ? '?'
        : deleted
          ? 'nothing: no program'
          : restart === 'argument'
            ? recording.argued
            : recording.restarted,
      problem: this.answered() && deleted ? recording.problem : null,
    };
  });

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.answered.set(guess);
    this.restart.set('again');
    this.progress.complete(this.slug());
  }
}

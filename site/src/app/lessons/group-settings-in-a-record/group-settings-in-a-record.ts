import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

const RIGHT = 'It starts, with 0 books';
const GUESSES = ['It starts, with 5 books', RIGHT, 'It does not start'] as const;
type Guess = (typeof GUESSES)[number];

type Version = 'plain' | 'checked';
type File = keyof typeof recording.files;

const VERSIONS: readonly SettingOption<Version>[] = [
  { value: 'plain', label: 'No rules' },
  { value: 'checked', label: '@Validated, with rules' },
];

/** Each recorded file, named by the line that differs. */
const FILES: readonly SettingOption<File>[] = (Object.keys(recording.files) as File[]).map(
  (file) => ({ value: file, label: recording.files[file].split('\n')[1] }),
);

@Component({
  selector: 'app-group-settings-in-a-record',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './group-settings-in-a-record.html',
  styleUrls: ['../../lesson/lesson.css', './group-settings-in-a-record.css'],
})
export class GroupSettingsInARecord {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly guesses = GUESSES;
  protected readonly right = RIGHT;
  protected readonly springBoot = recording.springBoot;
  protected readonly versions = VERSIONS;
  protected readonly files = FILES;
  protected readonly applicationCode = recording.application;
  protected readonly controllerCode = recording.controller;
  protected readonly solutionPropertiesCode = recording.solutionProperties;
  protected readonly solutionSettingsCode = recording.solutionSettings;
  protected readonly solutionApplicationCode = recording.solutionApplication;
  protected readonly solutionCode = recording.solution;

  protected readonly guess = signal<Guess | null>(null);
  /** The guess the run answered; null before the first run. */
  protected readonly answered = signal<Guess | null>(null);
  protected readonly version = signal<Version>('plain');
  protected readonly file = signal<File>('typo');

  protected readonly fileCode = computed(() => recording.files[this.file()]);
  protected readonly recordCode = computed(() => recording[this.version()]);
  protected readonly start = computed(() => {
    if (!this.answered()) return null;
    const checked = this.version() === 'checked';
    return recording.starts.find(
      (start) => start.checked === checked && start.file === this.file(),
    )!;
  });
  /** What the record holds, as /shop tells it. A program that did not start holds nothing. */
  protected readonly parts = computed(() => {
    const start = this.start();
    const values = /^(.*) lends up to (\d+) books$/.exec(start?.answer ?? '');
    const nothing = start ? '–' : '?';
    return [
      { name: 'name', value: values?.[1] ?? nothing },
      { name: 'maxBooks', value: values?.[2] ?? nothing },
    ];
  });

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.answered.set(guess);
    this.version.set('plain');
    this.file.set('typo');
    this.progress.complete(this.slug());
  }
}

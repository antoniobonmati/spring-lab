import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

const GUESSES = [
  'Corner Books takes real money',
  'null takes real money',
  'Corner Books takes test money',
] as const;
type Guess = (typeof GUESSES)[number];

/** The radio of a run with no profile: the recording names it with an empty text. */
const valueOf = (profile: string) => profile || 'none';

const PROFILES: readonly SettingOption<string>[] = recording.starts.map(({ profile }) => ({
  value: valueOf(profile),
  label: profile ? `--spring.profiles.active=${profile}` : 'No profile',
}));

/** The profile the question is about. */
const ASKED = 'prod';
/** What /shop answered with it. */
const RIGHT = recording.starts.find(({ profile }) => profile === ASKED)!.answer;

/** The profile files of the recorded runs; a profile without one has no entry. */
const PROFILE_FILES: Record<string, string> = { prod: recording.prod };

@Component({
  selector: 'app-one-profile-for-each-place',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './one-profile-for-each-place.html',
  styleUrls: ['../../lesson/lesson.css', './one-profile-for-each-place.css'],
})
export class OneProfileForEachPlace {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly guesses = GUESSES;
  protected readonly right = RIGHT;
  protected readonly springBoot = recording.springBoot;
  protected readonly profiles = PROFILES;
  protected readonly baseCode = recording.base;
  protected readonly prodCode = recording.prod;
  protected readonly settingsCode = recording.settings;
  protected readonly controllerCode = recording.controller;
  protected readonly solutionBaseCode = recording.solutionBase;
  protected readonly solutionDemoCode = recording.solutionDemo;

  protected readonly guess = signal<Guess | null>(null);
  /** The guess the run answered; null before the first run. */
  protected readonly answered = signal<Guess | null>(null);
  protected readonly picked = signal(ASKED);

  private readonly start = computed(() =>
    recording.starts.find(({ profile }) => valueOf(profile) === this.picked())!,
  );
  protected readonly response = computed(() => (this.answered() ? this.start() : null));
  /** The files Spring looks for in this run, the one that wins on top. */
  protected readonly layers = computed(() => {
    const { profile } = this.start();
    const base = { name: 'application.properties', content: recording.base as string | null };
    if (!profile) return [base];
    const name = `application-${profile}.properties`;
    return [{ name, content: PROFILE_FILES[profile] ?? null }, base];
  });
  protected readonly held = computed(() => {
    const response = this.response();
    return this.start().held.map(({ name }, index) => ({
      name,
      held: response?.held[index] ?? null,
    }));
  });

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.answered.set(guess);
    this.picked.set(ASKED);
    this.progress.complete(this.slug());
  }
}

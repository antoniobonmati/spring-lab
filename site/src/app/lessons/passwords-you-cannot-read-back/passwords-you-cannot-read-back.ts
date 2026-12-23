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

const WAYS: readonly SettingOption<Way>[] = [
  { value: 'asTyped', label: 'the password, as typed' },
  { value: 'sha256', label: 'its SHA-256 hash' },
  { value: 'bcrypt', label: 'what Spring’s PasswordEncoder gives' },
];

const CODE: Record<Way, { readonly code: string; readonly mark: string }> = {
  asTyped: { code: recording.asTyped, mark: 'return password.toString();' },
  sha256: { code: recording.sha256, mark: 'MessageDigest.getInstance("SHA-256")' },
  bcrypt: { code: recording.bcrypt, mark: 'createDelegatingPasswordEncoder()' },
};

const OUTCOMES = ['The same value', 'Two different values'] as const;
type Outcome = (typeof OUTCOMES)[number];

const EXPLANATIONS: Record<Way, string> = {
  asTyped:
    'Whoever reads the table, from a lost backup or a careless log, reads both passwords, and can try them on other sites.',
  sha256:
    'SHA-256 gives the same output for the same input, so equal rows give away equal passwords. It is also very fast, so a thief can try a long list of common passwords in little time.',
  bcrypt:
    'BCrypt mixes in a random salt, new each time, and keeps it inside the value. Signing in still works: the salt is read from the stored value and the work is done again.',
};

const outcomeOf = (way: Way): Outcome => OUTCOMES[recording.runs[way].same ? 0 : 1];

@Component({
  selector: 'app-passwords-you-cannot-read-back',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './passwords-you-cannot-read-back.html',
  styleUrls: ['../../lesson/lesson.css', './passwords-you-cannot-read-back.css'],
})
export class PasswordsYouCannotReadBack {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly recording = recording;
  protected readonly ways = WAYS;
  protected readonly outcomes = OUTCOMES;

  protected readonly way = signal<Way>('asTyped');
  protected readonly guess = signal<Outcome | null>(null);
  /** What the visitor predicted for the run they are looking at. */
  protected readonly predicted = signal<Outcome | null>(null);

  protected readonly code = computed(() => CODE[this.way()]);
  protected readonly explanation = computed(() => EXPLANATIONS[this.way()]);
  protected readonly run = computed(() =>
    this.predicted() === null ? null : recording.runs[this.way()],
  );
  /** The two rows of the table. Equal values carry the same number. */
  protected readonly rows = computed(() => {
    const run = this.run();
    return ['ana', 'ben'].map((name, index) => ({
      name,
      shape: run ? run.shape : '?',
      value: run ? (run.same ? 1 : index + 1) : null,
    }));
  });

  protected readonly verdict = computed(() => {
    const predicted = this.predicted();
    if (!predicted) return '';
    const outcome = outcomeOf(this.way());
    return predicted === outcome
      ? `Right: ${outcome.toLowerCase()}.`
      : `You said “${predicted}”. ${outcome}.`;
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

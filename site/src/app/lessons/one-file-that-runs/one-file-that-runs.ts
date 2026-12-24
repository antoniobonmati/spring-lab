import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Reading = 'file' | 'content';
type From = 'folders' | 'jar';

const READINGS: readonly SettingOption<Reading>[] = [
  { value: 'file', label: 'getFile()' },
  { value: 'content', label: 'getContentAsString()' },
];

const FROMS: readonly SettingOption<From>[] = [
  { value: 'folders', label: 'its folders, as in your editor' },
  { value: 'jar', label: 'one jar: java -jar' },
];

const GUESSES = [
  '200, with the same text',
  '500: the file cannot be read',
  'Nothing: the jar does not start',
] as const;
/** The status of reading the file from the jar, and the guess it makes right. */
const STATUS = recording.runs.fileFromJar.status;
const RIGHT = GUESSES.find((guess) => guess.startsWith(`${STATUS}`));
type Guess = (typeof GUESSES)[number];

const EXPLANATIONS: Record<Reading, Record<From, string>> = {
  file: {
    jar: 'getFile() asks for a file on disk. In a jar there is none: terms.txt is a piece inside shop.jar. The application starts, and fails only when somebody asks for the terms.',
    folders:
      'Run from its folders, terms.txt really is a file, so the same code works. Your editor and your tests run it this way, which is why nothing warned you.',
  },
  content: {
    jar: 'getContentAsString() reads the resource as a stream of bytes, wherever it is. It works inside the jar too. This is the fix.',
    folders: 'Reading the content works from the folders as well, so there is one way to write it.',
  },
};

@Component({
  selector: 'app-one-file-that-runs',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './one-file-that-runs.html',
  styleUrls: ['../../lesson/lesson.css', './one-file-that-runs.css'],
})
export class OneFileThatRuns {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly recording = recording;
  protected readonly readings = READINGS;
  protected readonly froms = FROMS;
  protected readonly guesses = GUESSES;

  protected readonly guess = signal<Guess | null>(null);
  /** The guess the run answered; null before the first run. */
  protected readonly answered = signal<Guess | null>(null);
  protected readonly reading = signal<Reading>('file');
  protected readonly from = signal<From>('folders');

  protected readonly reply = computed(() => {
    if (!this.answered()) return null;
    const run = `${this.reading()}From${this.from() === 'jar' ? 'Jar' : 'Folders'}` as const;
    return recording.runs[run];
  });
  protected readonly explanation = computed(() => EXPLANATIONS[this.reading()][this.from()]);

  protected readonly verdict = computed(() =>
    this.answered() === RIGHT
      ? `Right: ${STATUS}, the file cannot be read.`
      : `You said “${this.answered()}”. It answers ${STATUS}: the file cannot be read.`,
  );

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.answered.set(guess);
    this.reading.set('file');
    this.from.set('jar');
    this.progress.complete(this.slug());
  }
}

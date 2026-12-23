import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DbTable } from '../../lesson/db-table';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

const RIGHT = 'The program does not start';
const GUESSES = ['It answers an empty list', 'It answers 500', RIGHT] as const;
type Guess = (typeof GUESSES)[number];

type Method = keyof typeof recording.code;

const METHODS: readonly SettingOption<Method>[] = [
  { value: 'findByTitel', label: 'findByTitel', note: 'the typing mistake' },
  { value: 'findByTitle', label: 'findByTitle' },
  { value: 'findByTitleContaining', label: 'findByTitleContaining' },
];

const TITLES = [
  { value: 'Dune', label: 'title=Dune' },
  { value: 'dune', label: 'title=dune' },
];

const START = [
  { word: 'find', means: 'look for books' },
  { word: 'By', means: 'where' },
];

/** What each name says, piece by piece. */
const PIECES: Record<Method, readonly { word: string; means: string; unknown?: boolean }[]> = {
  findByTitel: [...START, { word: 'Titel', means: 'Book has no field titel', unknown: true }],
  findByTitle: [...START, { word: 'Title', means: 'the title is the one you pass' }],
  findByTitleContaining: [
    ...START,
    { word: 'Title', means: 'the title' },
    { word: 'Containing', means: 'has yours inside' },
  ],
};

@Component({
  selector: 'app-ask-with-a-method-name',
  imports: [BuildIt, CodeBehind, CodeSample, DbTable, DeepDive, Experiment, Setting],
  templateUrl: './ask-with-a-method-name.html',
  styleUrls: ['../../lesson/lesson.css', './ask-with-a-method-name.css'],
})
export class AskWithAMethodName {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly guesses = GUESSES;
  protected readonly right = RIGHT;
  protected readonly methods = METHODS;
  protected readonly titles = TITLES;
  protected readonly recording = recording;
  protected readonly columns = ['id', 'title'];
  protected readonly exactSql = recording.runs[0].sql;
  protected readonly partSql = recording.runs[1].sql;

  protected readonly guess = signal<Guess | null>(null);
  /** The guess the run answered; null before the first run. */
  protected readonly answered = signal<Guess | null>(null);
  protected readonly method = signal<Method>('findByTitel');
  protected readonly title = signal('Dune');

  protected readonly code = computed(() => recording.code[this.method()]);
  protected readonly result = computed(() =>
    this.answered() ? recording.runs.find(({ method }) => method === this.method())! : null,
  );
  protected readonly found = computed<readonly string[]>(
    () => this.result()?.answers.find(({ asked }) => asked === this.title())?.titles ?? [],
  );
  protected readonly pieces = computed(() =>
    PIECES[this.method()].map((piece) =>
      // The run is what tells whether the last piece names a field.
      piece.unknown && !this.answered() ? { ...piece, means: '?', unknown: false } : piece,
    ),
  );
  protected readonly rows = computed(() =>
    recording.shelf.map((title, index) => ({
      cells: [index + 1, title],
      note: this.found().includes(title) ? 'found' : undefined,
    })),
  );

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.answered.set(guess);
    this.method.set('findByTitel');
    this.title.set('Dune');
    this.progress.complete(this.slug());
  }
}

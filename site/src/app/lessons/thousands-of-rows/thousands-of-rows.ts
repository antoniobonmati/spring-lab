import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Ids = keyof typeof recording.runs;
type Loop = keyof (typeof recording.runs)[Ids];

const IDS: readonly SettingOption<Ids>[] = [
  { value: 'identity', label: 'an identity column' },
  { value: 'sequence', label: 'a sequence' },
  { value: 'assigned', label: 'your own code' },
];

const LOOPS: readonly SettingOption<Loop>[] = [
  { value: 'saveAll', label: 'one saveAll' },
  { value: 'chunks', label: '50 at a time, then flush and clear' },
];

const EXPLANATIONS: Record<Ids, string> = {
  identity:
    'With an identity column the id exists only once the row is inserted, and Hibernate needs it at once. So it sends each insert as you save it and does not batch them, although you asked.',
  sequence:
    'A sequence gives ids before any row exists: Hibernate takes 50 ids in one call, holds the inserts back and sends them 50 at a time. 101 calls for ids, 100 batches.',
  assigned:
    'With the id already set, save() cannot tell a new row from an old one, so it merges: one select for each row to look for it, and only then the batches.',
};

const HELD: Record<Loop, string> = {
  saveAll: 'The persistence context ended up holding all 5,000 objects.',
  chunks: 'Flush and clear changed no call. It held 50 objects at most instead of 5,000.',
};

const MARKS: Record<Ids, string> = {
  identity: '@GeneratedValue(strategy = GenerationType.IDENTITY)',
  sequence: '@GeneratedValue(strategy = GenerationType.SEQUENCE)',
  assigned: 'private Long id;',
};

const number = (value: number) => value.toLocaleString('en');

interface Result {
  readonly guess: number;
  readonly calls: number;
  readonly explanation: string;
  readonly held: string;
}

@Component({
  selector: 'app-thousands-of-rows',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './thousands-of-rows.html',
  styleUrls: ['../../lesson/lesson.css', './thousands-of-rows.css'],
})
export class ThousandsOfRows {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly choices = [100, 201, 5000, 5100];
  protected readonly ids = IDS;
  protected readonly loops = LOOPS;
  protected readonly number = number;
  protected readonly rows = recording.rows;
  protected readonly springBoot = recording.springBoot;
  protected readonly importerCode = recording.importer;
  protected readonly properties = recording.properties;
  protected readonly ticketCode = recording.ticket;
  protected readonly ticketRepositoryCode = recording.ticketRepository;
  protected readonly ticketImportCode = recording.ticketImport;

  protected readonly id = signal<Ids>('identity');
  protected readonly loop = signal<Loop>('saveAll');
  protected readonly guess = signal<number | null>(null);
  protected readonly result = signal<Result | null>(null);

  protected readonly entity = computed(() => recording[this.id()]);
  protected readonly entityMark = computed(() => MARKS[this.id()]);
  protected readonly importerMark = computed(() =>
    this.loop() === 'saveAll' ? 'products.saveAll(rows);' : 'entities.clear();',
  );
  // What the run showed, or nothing before it.
  protected readonly seen = computed(() => this.result() && recording.runs[this.id()][this.loop()]);

  protected chooseId(id: Ids): void {
    this.id.set(id);
    this.forget();
  }

  protected chooseLoop(loop: Loop): void {
    this.loop.set(loop);
    this.forget();
  }

  private forget(): void {
    this.guess.set(null);
    this.result.set(null);
  }

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    const id = this.id();
    const loop = this.loop();
    this.result.set({
      guess,
      calls: recording.runs[id][loop].calls,
      explanation: EXPLANATIONS[id],
      held: HELD[loop],
    });
    this.progress.complete(this.slug());
  }
}

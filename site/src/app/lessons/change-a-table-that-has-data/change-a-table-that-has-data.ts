import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Migration = keyof typeof recording.runs;

const MIGRATIONS: readonly SettingOption<Migration>[] = [
  { value: 'notNull', label: 'only NOT NULL' },
  { value: 'withDefault', label: 'NOT NULL, with a default' },
  { value: 'fill', label: 'add, fill, then require' },
];

const MARKS: Record<Migration, string> = {
  notNull: 'not null',
  withDefault: "default 'unknown'",
  fill: 'update customer set country',
};

const OUTCOMES = ['Starts, country empty', 'Starts, country filled', 'Does not start'] as const;
type Outcome = (typeof OUTCOMES)[number];

const PHRASES: Record<Outcome, string> = {
  'Starts, country empty': 'production starts, with every country empty',
  'Starts, country filled': 'production starts, with every country filled',
  'Does not start': 'production does not start',
};

const EXPLANATIONS: Record<Migration, string> = {
  notNull:
    'A NOT NULL column needs a value in every row, and PostgreSQL has none to give the three old ones. It refuses and Flyway stops the application, so the new version of your application never comes up. On the empty test database there was no row to refuse.',
  withDefault:
    'Each old row got the default, so the rule holds at once. All three now say unknown, and a new row that forgets its country gets it too, silently. Good when one value really is true for all of them.',
  fill: 'The column starts empty, the update gives each row its own value from data you already have, and only then does it become required. A default cannot do that.',
};

function outcomeOf(migration: Migration): Outcome {
  const { started, after } = recording.runs[migration].production;
  if (!started) return 'Does not start';
  const country = after.columns.indexOf('country');
  return after.rows.every((row) => row[country])
    ? 'Starts, country filled'
    : 'Starts, country empty';
}

@Component({
  selector: 'app-change-a-table-that-has-data',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './change-a-table-that-has-data.html',
  styleUrls: ['../../lesson/lesson.css', './change-a-table-that-has-data.css'],
})
export class ChangeATableThatHasData {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly recording = recording;
  protected readonly migrations = MIGRATIONS;
  protected readonly outcomes = OUTCOMES;

  protected readonly migration = signal<Migration>('notNull');
  protected readonly guess = signal<Outcome | null>(null);
  /** What the visitor predicted for the run they are looking at. */
  protected readonly predicted = signal<Outcome | null>(null);

  protected readonly run = computed(() => recording.runs[this.migration()]);
  protected readonly mark = computed(() => MARKS[this.migration()]);
  protected readonly explanation = computed(() => EXPLANATIONS[this.migration()]);

  protected readonly databases = computed(() => {
    const production = this.predicted() ? this.run().production : null;
    return [
      { kind: 'tests', title: 'Your tests: an empty database', start: this.run().empty },
      { kind: 'production', title: 'Production: three customers', start: production },
    ].map((database) => ({ ...database, table: database.start?.after ?? recording.before }));
  });

  protected readonly verdict = computed(() => {
    const predicted = this.predicted();
    if (!predicted) return '';
    const outcome = outcomeOf(this.migration());
    return predicted === outcome
      ? `Right: ${PHRASES[outcome]}.`
      : `You said “${predicted}”. In fact ${PHRASES[outcome]}.`;
  });

  protected choose(migration: Migration): void {
    this.migration.set(migration);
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

import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DbRow, DbTable } from '../../lesson/db-table';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

const RIGHT = 'Emma twice, and Dune';
const GUESSES = ['Emma and Dune', RIGHT, 'Only Emma'] as const;
type Guess = (typeof GUESSES)[number];

type Rule = 'controller' | 'service';

const RULES: readonly SettingOption<Rule>[] = [
  { value: 'controller', label: 'BookController' },
  { value: 'service', label: 'BookService' },
];

/** What each address does with a title before it is saved. */
const DOORS: Record<Rule, readonly { path: string; does: string }[]> = {
  controller: [
    { path: '/books', does: 'asks: is it there?' },
    { path: '/imports', does: 'just saves' },
  ],
  service: [
    { path: '/books', does: 'asks the service' },
    { path: '/imports', does: 'asks the service' },
  ],
};

@Component({
  selector: 'app-where-does-the-rule-go',
  imports: [BuildIt, CodeBehind, CodeSample, DbTable, DeepDive, Experiment, Setting],
  templateUrl: './where-does-the-rule-go.html',
  styleUrls: ['../../lesson/lesson.css', './where-does-the-rule-go.css'],
})
export class WhereDoesTheRuleGo {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly guesses = GUESSES;
  protected readonly right = RIGHT;
  protected readonly options = RULES;
  protected readonly recording = recording;
  protected readonly columns = ['title'];
  protected readonly list = recording.runs[0].steps[2].sent;

  protected readonly guess = signal<Guess | null>(null);
  /** The guess the run answered; null before the first run. */
  protected readonly answered = signal<Guess | null>(null);
  protected readonly rule = signal<Rule>('controller');

  private readonly steps = computed(
    () => recording.runs.find(({ rule }) => rule === this.rule())!.steps,
  );
  protected readonly imported = computed(() => (this.answered() ? this.steps()[2].body : '?'));
  protected readonly doors = computed(() =>
    DOORS[this.rule()].map((door) =>
      // What the second address does with a title is what the run shows.
      door.path === '/imports' && !this.answered() ? { ...door, does: '?' } : door,
    ),
  );
  /** The library before the import, and after it once the run has answered. */
  protected readonly rows = computed<readonly DbRow[]>(() => {
    const [, before, after] = this.steps();
    const titles = this.answered() ? after.titles : before.titles;
    return titles.map((title, index) => ({
      cells: [title],
      note: index < before.titles.length ? undefined : 'new',
    }));
  });

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.answered.set(guess);
    this.rule.set('controller');
    this.progress.complete(this.slug());
  }
}

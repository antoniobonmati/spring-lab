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
  { value: 'list', label: 'adds the line to the order’s list' },
  { value: 'owner', label: 'sets the line’s order, and saves the line' },
  { value: 'both', label: 'calls order.addLine, which does both' },
];

const CODE: Record<Way, { readonly code: string; readonly mark: string }> = {
  list: { code: recording.addToList, mark: 'order.getLines().add(' },
  owner: { code: recording.setOrder, mark: 'line.setOrder(order);' },
  both: { code: recording.addBoth, mark: 'order.addLine(new OrderLine(product));' },
};

const OUTCOMES = ['With its order', 'With no order', 'Not saved'] as const;
type Outcome = (typeof OUTCOMES)[number];

const PHRASES: Record<Outcome, string> = {
  'With its order': 'is saved with its order',
  'With no order': 'is saved with no order',
  'Not saved': 'is not saved',
};

const EXPLANATIONS: Record<Way, string> = {
  list: 'The line was saved, because the cascade saves what is in the list. But Hibernate writes order_id from the line’s own order field, which nobody set. The list is only a view, as mappedBy says. Inside the method everything looked right.',
  owner:
    'The line knows its order, and that is the side Hibernate reads. The row is linked, although you never touched the list. The side with the foreign key owns the relation.',
  both: 'addLine sets both sides: the line’s order, for the database, and the list, for the Java code that runs afterwards. Nothing can disagree.',
};

const lines = (count: number) => `${count} lines`;

function outcomeOf(way: Way): Outcome {
  const added = recording.runs[way].rows.find((row) => row.product === recording.product);
  if (!added) return 'Not saved';
  return added.orderId === null ? 'With no order' : 'With its order';
}

@Component({
  selector: 'app-who-owns-the-relation',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './who-owns-the-relation.html',
  styleUrls: ['../../lesson/lesson.css', './who-owns-the-relation.css'],
})
export class WhoOwnsTheRelation {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly recording = recording;
  protected readonly ways = WAYS;
  protected readonly outcomes = OUTCOMES;

  protected readonly way = signal<Way>('list');
  protected readonly guess = signal<Outcome | null>(null);
  /** What the visitor predicted for the run they are looking at. */
  protected readonly predicted = signal<Outcome | null>(null);

  protected readonly code = computed(() => CODE[this.way()]);
  protected readonly explanation = computed(() => EXPLANATIONS[this.way()]);
  protected readonly run = computed(() =>
    this.predicted() === null ? null : recording.runs[this.way()],
  );

  /** The table: the three lines that were there, and after a run what it added. */
  protected readonly rows = computed(
    () =>
      this.run()?.rows ??
      recording.runs.list.rows.filter((row) => row.product !== recording.product),
  );

  protected readonly counts = computed(() => {
    const run = this.run();
    return [
      { when: 'In the method that added it', count: run ? lines(run.inMethod) : '?' },
      { when: 'The next time it is loaded', count: run ? lines(run.nextLoad) : '?' },
    ];
  });

  protected readonly verdict = computed(() => {
    const predicted = this.predicted();
    if (!predicted) return '';
    const outcome = outcomeOf(this.way());
    const fact = `the ${recording.product} ${PHRASES[outcome]}`;
    return predicted === outcome
      ? `Right: ${fact}.`
      : `You said “${predicted}”. ${fact[0].toUpperCase()}${fact.slice(1)}.`;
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

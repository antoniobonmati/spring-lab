import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Application = keyof typeof recording.runs;

const APPLICATIONS: readonly SettingOption<Application>[] = [
  { value: 'unversioned', label: 'has no @Version' },
  { value: 'ignored', label: 'has @Version on the entity' },
  { value: 'carried', label: 'has @Version, and saves the form’s version' },
];

const CODE: Record<Application, { readonly code: string; readonly mark: string }> = {
  unversioned: { code: recording.unversioned, mark: 'product.change(' },
  ignored: { code: recording.versioned, mark: 'product.change(' },
  carried: { code: recording.carried, mark: 'form.version()' },
};

const EXPLANATIONS: Record<Application, string> = {
  unversioned:
    'Ben’s form still held the old price, and saving a form writes every field. Nobody got an error: Ana’s change is simply gone. Both saves were @Transactional, and that could not help.',
  ignored:
    'The service loads the product as it is now, with Ana’s version, and copies Ben’s form over it. Hibernate compares that version with itself and is satisfied. The version has to travel to the browser and back.',
  carried:
    'Ben’s form says version 0, and the row says 1. Hibernate refuses to save, the handler answers 409 Conflict, and Ana’s price is safe. Ben can reload, see 12, and fix the name again.',
};

const ANSWERS: Record<number, string> = { 200: '200 OK', 409: '409 Conflict' };

interface Form {
  readonly name: string;
  readonly price: number;
  readonly version: number | null;
}

const fields = ({ name, price, version }: Form) =>
  `${name}, ${price}` + (version === null ? '' : `, version ${version}`);

@Component({
  selector: 'app-two-people-edit-the-same-row',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './two-people-edit-the-same-row.html',
  styleUrls: ['../../lesson/lesson.css', './two-people-edit-the-same-row.css'],
})
export class TwoPeopleEditTheSameRow {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly recording = recording;
  protected readonly applications = APPLICATIONS;
  protected readonly prices = [10, 12] as const;

  protected readonly application = signal<Application>('unversioned');
  protected readonly guess = signal<number | null>(null);
  /** What the visitor predicted for the run they are looking at. */
  protected readonly predicted = signal<number | null>(null);

  protected readonly code = computed(() => CODE[this.application()]);
  protected readonly explanation = computed(() => EXPLANATIONS[this.application()]);
  protected readonly run = computed(() =>
    this.predicted() === null ? null : recording.runs[this.application()],
  );
  protected readonly row = computed(() => this.run()?.row ?? recording.before);

  /** What each of the two saw and sent. Before the run, without versions and answers. */
  protected readonly people = computed(() => {
    const shown = recording.runs[this.application()];
    const run = this.run();
    const form = (value: Form) => fields(run ? value : { ...value, version: null });
    return [
      { name: 'Ana', saves: 'Saves', edit: shown.ana },
      { name: 'Ben', saves: 'Then saves', edit: shown.ben },
    ].map(({ name, saves, edit }) => ({
      name,
      opened: form(edit.opened),
      saves,
      sent: form(edit.sent),
      status: run ? ANSWERS[edit.status] : '?',
    }));
  });

  protected readonly updates = computed(() => {
    const run = this.run();
    return run ? [...run.ana.updates, ...run.ben.updates] : [];
  });

  protected readonly verdict = computed(() => {
    const run = this.run();
    if (!run) return '';
    return this.predicted() === run.row.price
      ? `Right: the price is ${run.row.price}.`
      : `You said ${this.predicted()}. The price is ${run.row.price}.`;
  });

  protected choose(application: Application): void {
    this.application.set(application);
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

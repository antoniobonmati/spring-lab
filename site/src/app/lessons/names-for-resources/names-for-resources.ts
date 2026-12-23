import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Naming = keyof typeof recording.runs;

const NAMINGS: readonly SettingOption<Naming>[] = [
  { value: 'verbs', label: 'an action: /deleteOrder' },
  { value: 'resources', label: 'a thing: /orders/7' },
];

const CODE: Record<Naming, { readonly code: string; readonly mark: string }> = {
  verbs: { code: recording.verbs, mark: '@RequestMapping("/deleteOrder")' },
  resources: { code: recording.resources, mark: '@DeleteMapping("/{id}")' },
};

const EXPLANATIONS: Record<Naming, string> = {
  verbs:
    '@RequestMapping without a method takes every method. The word delete in the address means nothing to Spring, so the GET of a link preview or a crawler deletes the order too.',
  resources:
    'The address names a thing, and the method says what to do with it. Spring maps each method apart. A method that nobody mapped gets 405, with the ones that exist in the Allow header.',
};

const deletions = (naming: Naming) =>
  recording.runs[naming].answers.filter((answer) => answer.deleted).length;

@Component({
  selector: 'app-names-for-resources',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './names-for-resources.html',
  styleUrls: ['../../lesson/lesson.css', './names-for-resources.css'],
})
export class NamesForResources {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly recording = recording;
  protected readonly namings = NAMINGS;
  protected readonly counts = [1, 2, 4] as const;

  protected readonly naming = signal<Naming>('verbs');
  protected readonly guess = signal<number | null>(null);
  /** What the visitor predicted for the run they are looking at. */
  protected readonly predicted = signal<number | null>(null);

  protected readonly code = computed(() => CODE[this.naming()]);
  protected readonly explanation = computed(() => EXPLANATIONS[this.naming()]);

  /** The four requests. Before the run, without what came back. */
  protected readonly requests = computed(() => {
    const run = recording.runs[this.naming()];
    const shown = this.predicted() !== null;
    return run.answers.map(({ method, status, allow, deleted }) => ({
      method,
      address: run.address,
      status: shown ? status : '?',
      allow: shown ? allow : null,
      order: shown ? (deleted ? 'deleted' : 'still there') : '?',
    }));
  });

  protected readonly verdict = computed(() => {
    const predicted = this.predicted();
    if (predicted === null) return '';
    const count = deletions(this.naming());
    const fact =
      count === 1 ? 'only 1 of the 4 requests deletes it' : `${count} of the 4 requests delete it`;
    return predicted === count
      ? `Right: ${fact}.`
      : `You said ${predicted}. ${count === 1 ? 'Only 1' : count} of the 4 requests ${count === 1 ? 'deletes' : 'delete'} it.`;
  });

  protected choose(naming: Naming): void {
    this.naming.set(naming);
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

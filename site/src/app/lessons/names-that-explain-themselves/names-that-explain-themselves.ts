import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Rename = keyof typeof recording.runs;

const RENAMES: readonly SettingOption<Rename>[] = [
  { value: 'classRenamed', label: 'the class and the method' },
  { value: 'parameterRenamed', label: 'the method’s parameter, q' },
  { value: 'pinned', label: 'the parameter, and you write "q" in @RequestParam' },
];

const EXPLANATIONS: Record<Rename, string> = {
  classRenamed:
    'Nobody outside sees these names. The address comes from @GetMapping, so the class and the method can be called whatever reads best.',
  parameterRenamed:
    'Spring takes the name of the query parameter from the name of your parameter. Call it searchText and Spring wants ?searchText=…, so the old request misses a required value.',
  pinned:
    'With the name written in the annotation, the Java name is yours again. What is in quotes is the promise to your clients.',
};

@Component({
  selector: 'app-names-that-explain-themselves',
  imports: [BuildIt, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './names-that-explain-themselves.html',
  styleUrls: ['../../lesson/lesson.css', './names-that-explain-themselves.css'],
})
export class NamesThatExplainThemselves {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly recording = recording;
  protected readonly renames = RENAMES;
  protected readonly statuses = [200, 400, 404] as const;

  protected readonly rename = signal<Rename>('classRenamed');
  protected readonly guess = signal<number | null>(null);
  /** What the visitor predicted for the run they are looking at. */
  protected readonly predicted = signal<number | null>(null);

  protected readonly run = computed(() => recording.runs[this.rename()]);
  protected readonly explanation = computed(() => EXPLANATIONS[this.rename()]);

  protected readonly verdict = computed(() => {
    const predicted = this.predicted();
    if (predicted === null) return '';
    const { status } = this.run();
    return predicted === status
      ? `Right: the app gets ${status}.`
      : `You said ${predicted}. The app gets ${status}.`;
  });

  protected choose(rename: Rename): void {
    this.rename.set(rename);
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

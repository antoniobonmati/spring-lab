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
  { value: 'plain', label: 'with RestClient, and nothing more' },
  { value: 'declared', label: 'through an interface it declares' },
  { value: 'translated', label: 'with a rule for the warehouse’s 404' },
];

const EXPLANATIONS: Record<Way, string> = {
  plain:
    'To RestClient, a status of 400 or more is not an answer: it is an exception. Nobody caught it, and Spring turns an exception it knows nothing about into 500. Your customer is told that the shop broke, because the warehouse did not find something.',
  declared:
    'Nicer to write, same behaviour. Behind the interface is a RestClient, and the 404 is thrown just the same. An interface hides the HTTP call, not what can go wrong with it.',
  translated:
    'onStatus says what the warehouse’s 404 means to you. Here your customer should hear the same. Only you know that: in another call a 404 could mean that your own address is wrong, and then 500 is the honest answer.',
};

@Component({
  selector: 'app-call-another-api',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './call-another-api.html',
  styleUrls: ['../../lesson/lesson.css', './call-another-api.css'],
})
export class CallAnotherApi {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly recording = recording;
  protected readonly ways = WAYS;
  protected readonly statuses = [200, 404, 500] as const;

  protected readonly way = signal<Way>('plain');
  protected readonly guess = signal<number | null>(null);
  /** What the visitor predicted for the run they are looking at. */
  protected readonly predicted = signal<number | null>(null);

  protected readonly run = computed(() => recording.runs[this.way()]);
  protected readonly explanation = computed(() => EXPLANATIONS[this.way()]);

  protected readonly verdict = computed(() => {
    const predicted = this.predicted();
    if (predicted === null) return '';
    const { shop } = this.run();
    return predicted === shop
      ? `Right: the shop answers ${shop}.`
      : `You said ${predicted}. The shop answers ${shop}.`;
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

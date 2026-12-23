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
  { value: 'status', label: 'throws ResponseStatusException' },
  { value: 'handler', label: 'throws its own, with an @ExceptionHandler' },
  { value: 'annotated', label: 'also writes it in @ApiResponse' },
];

const OUTCOMES = ['Neither', 'Only one product', 'Both'] as const;
type Outcome = (typeof OUTCOMES)[number];

const FACTS: Record<Outcome, string> = {
  Neither: 'neither address says it can answer 404',
  'Only one product': 'only the address of one product says it can answer 404',
  Both: 'both addresses say they can answer 404',
};

const EXPLANATIONS: Record<Way, string> = {
  status:
    'springdoc reads your mappings, parameters and return types. It does not read what a method does, so a status thrown inside one is not in the document.',
  handler:
    'springdoc reads the @ResponseStatus of an @ExceptionHandler, but not which methods can throw the exception. So it writes 404 on every address, also on the list, which never answers it.',
  annotated:
    '@ApiResponse says it on one method, where it is true. Nothing checks that the words still match the code, so let a test read the document.',
};

function outcomeOf(way: Way): Outcome {
  const promised = Object.values(recording.runs[way].promises).filter((statuses) =>
    statuses.includes('404'),
  ).length;
  return OUTCOMES[promised];
}

@Component({
  selector: 'app-document-it-from-the-code',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './document-it-from-the-code.html',
  styleUrls: ['../../lesson/lesson.css', './document-it-from-the-code.css'],
})
export class DocumentItFromTheCode {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly recording = recording;
  protected readonly ways = WAYS;
  protected readonly outcomes = OUTCOMES;

  protected readonly way = signal<Way>('status');
  protected readonly guess = signal<Outcome | null>(null);
  /** What the visitor predicted for the run they are looking at. */
  protected readonly predicted = signal<Outcome | null>(null);

  protected readonly explanation = computed(() => EXPLANATIONS[this.way()]);
  protected readonly run = computed(() =>
    this.predicted() === null ? null : recording.runs[this.way()],
  );
  /** The addresses of the document. Before the run, without what it promises. */
  protected readonly addresses = computed(() =>
    Object.entries(recording.runs[this.way()].promises).map(([path, statuses]) => ({
      path,
      statuses: this.run() ? statuses : null,
    })),
  );

  protected readonly verdict = computed(() => {
    const predicted = this.predicted();
    if (!predicted) return '';
    const outcome = outcomeOf(this.way());
    const fact = FACTS[outcome];
    return predicted === outcome
      ? `Right: ${fact}.`
      : `You said “${predicted}”. ${fact.charAt(0).toUpperCase()}${fact.slice(1)}.`;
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

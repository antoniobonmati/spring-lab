import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

const RIGHT = 'Nothing more';
const GUESSES = [
  'It saves what its methods change',
  'It checks what its methods receive',
  RIGHT,
] as const;
type Guess = (typeof GUESSES)[number];

type Above = '@Service' | '@Component' | 'nothing';

const ABOVE: readonly SettingOption<Above>[] = [
  { value: '@Service', label: '@Service' },
  { value: '@Component', label: '@Component' },
  { value: 'nothing', label: 'Nothing' },
];

const SERVICE: Record<Above, string> = {
  '@Service': recording.service,
  '@Component': recording.component,
  nothing: recording.plain,
};

@Component({
  selector: 'app-controller-service-repository',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './controller-service-repository.html',
  styleUrls: ['../../lesson/lesson.css', './controller-service-repository.css'],
})
export class ControllerServiceRepository {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly guesses = GUESSES;
  protected readonly right = RIGHT;
  protected readonly options = ABOVE;
  protected readonly recording = recording;

  protected readonly guess = signal<Guess | null>(null);
  /** The guess the run answered; null before the first run. */
  protected readonly answered = signal<Guess | null>(null);
  protected readonly above = signal<Above>('@Service');

  protected readonly service = computed(() => SERVICE[this.above()]);
  protected readonly result = computed(() =>
    this.answered() ? recording.runs.find(({ above }) => above === this.above())! : null,
  );
  protected readonly layers = computed(() => [
    { name: 'BookController', above: '@RestController', job: 'the web: addresses and JSON' },
    {
      name: 'BookService',
      above: this.above() === 'nothing' ? 'no annotation' : this.above(),
      job: 'the work of the library: it trims the title',
      chosen: true,
    },
    { name: 'BookRepository', above: 'no annotation', job: 'the database: save and find' },
  ]);

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.answered.set(guess);
    this.above.set('@Service');
    this.progress.complete(this.slug());
  }
}

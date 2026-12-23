import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Shop = keyof typeof recording.runs;

const SHOPS: readonly SettingOption<Shop>[] = [
  { value: 'noLimit', label: 'sets no limit on the call' },
  { value: 'limit', label: 'gives up after 1 second' },
  { value: 'virtual', label: 'sets no limit, but runs on virtual threads' },
];

const OUTCOMES = ['At once', 'When the shop gives up', 'When the warehouse answers'] as const;
type Outcome = (typeof OUTCOMES)[number];

const EXPLANATIONS: Record<Shop, string> = {
  noLimit:
    'Each waiting customer holds one of the shop’s threads. With both held, nobody is left to serve /about, which needs no warehouse at all. Spring Boot sets no time limit on a call, so this lasts as long as the silence does.',
  limit:
    'After one second without an answer the call fails, the shop answers 503 and the thread is free again, for Cleo. The limit does not make the warehouse faster: it stops its silence from becoming yours.',
  virtual:
    'With virtual threads a waiting request costs little, so there is always one for Cleo. But Ana and Ben still wait for as long as the warehouse does. Virtual threads do not replace the limit.',
};

/** When the third customer is answered, as the run's order says. */
function outcomeOf(shop: Shop): Outcome {
  const { about, first } = recording.runs[shop];
  if (!about.whileSilent) return 'When the warehouse answers';
  return first === '/about' ? 'At once' : 'When the shop gives up';
}

@Component({
  selector: 'app-set-a-limit-on-waiting',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './set-a-limit-on-waiting.html',
  styleUrls: ['../../lesson/lesson.css', './set-a-limit-on-waiting.css'],
})
export class SetALimitOnWaiting {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly recording = recording;
  protected readonly shops = SHOPS;
  protected readonly outcomes = OUTCOMES;

  protected readonly shop = signal<Shop>('noLimit');
  protected readonly guess = signal<Outcome | null>(null);
  /** What the visitor predicted for the run they are looking at. */
  protected readonly predicted = signal<Outcome | null>(null);

  protected readonly properties = computed(() => recording.runs[this.shop()].properties.join('\n'));
  protected readonly explanation = computed(() => EXPLANATIONS[this.shop()]);

  /** The three customers, grouped by when the shop answered them. */
  protected readonly zones = computed(() => {
    const run = this.predicted() === null ? null : recording.runs[this.shop()];
    const customers = [
      { name: 'Ana', path: '/products/1', answer: run?.customers },
      { name: 'Ben', path: '/products/1', answer: run?.customers },
      { name: 'Cleo', path: '/about', answer: run?.about },
    ];
    if (!run) return [{ title: 'Waiting', customers }];
    return [
      {
        title: 'While the warehouse is silent',
        customers: customers.filter(({ answer }) => answer?.whileSilent),
      },
      {
        title: 'Only after it answers',
        customers: customers.filter(({ answer }) => !answer?.whileSilent),
      },
    ];
  });

  protected readonly verdict = computed(() => {
    const predicted = this.predicted();
    if (!predicted) return '';
    const outcome = outcomeOf(this.shop());
    const fact = `Cleo is answered ${outcome.toLowerCase()}.`;
    return predicted === outcome ? `Right: ${fact}` : `You said “${predicted}”. ${fact}`;
  });

  protected choose(shop: Shop): void {
    this.shop.set(shop);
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

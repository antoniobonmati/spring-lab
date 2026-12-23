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
  { value: 'noKey', label: 'just tries again' },
  { value: 'freshKey', label: 'sends a random key with each try' },
  { value: 'orderKey', label: 'sends a key made from the order' },
];

const EXPLANATIONS: Record<Shop, string> = {
  noKey:
    'The shop only knows that no answer came back. It cannot know that the money had already moved, so to the bank each try is a new payment. @Retryable runs the method again, whatever the method does.',
  freshKey:
    'A key helps only if the bank can recognise it. UUID.randomUUID() runs again on every try, so the bank still sees three different payments.',
  orderKey:
    'The key is the same on every try, because it is made from what is being paid: order 7. The bank takes the money once and answers the later tries without taking it again. Three requests, one payment.',
};

@Component({
  selector: 'app-try-again-carefully',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './try-again-carefully.html',
  styleUrls: ['../../lesson/lesson.css', './try-again-carefully.css'],
})
export class TryAgainCarefully {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly recording = recording;
  protected readonly shops = SHOPS;
  protected readonly counts = [1, 2, 3] as const;

  protected readonly shop = signal<Shop>('noKey');
  protected readonly guess = signal<number | null>(null);
  /** What the visitor predicted for the run they are looking at. */
  protected readonly predicted = signal<number | null>(null);

  protected readonly explanation = computed(() => EXPLANATIONS[this.shop()]);

  /** What the bank got, once the run is on screen. */
  protected readonly attempts = computed(() =>
    this.predicted() === null ? [] : recording.runs[this.shop()].attempts,
  );
  protected readonly taken = computed(
    () => this.attempts().filter((attempt) => attempt.charged).length * recording.euros,
  );

  protected readonly verdict = computed(() => {
    const predicted = this.predicted();
    if (predicted === null) return '';
    const { charges } = recording.runs[this.shop()];
    const times = charges === 1 ? 'once' : `${charges} times`;
    return predicted === charges
      ? `Right: the card is charged ${times}.`
      : `You said ${predicted}. The card is charged ${times}.`;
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

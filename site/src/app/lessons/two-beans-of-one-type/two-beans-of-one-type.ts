import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Primary = keyof typeof recording.gateways;
type Asks = keyof typeof recording.checkouts;

const PRIMARY: readonly SettingOption<Primary>[] = [
  { value: 'plain', label: 'no' },
  { value: 'primary', label: 'yes' },
];

const ASKS: readonly SettingOption<Asks>[] = [
  { value: 'stripe', label: 'PaymentGateway stripe' },
  { value: 'gateway', label: 'PaymentGateway gateway' },
  { value: 'qualifier', label: '@Qualifier("stripe") PaymentGateway gateway' },
];

const PARAMETERS: Record<Asks, string> = {
  stripe: 'NamedCheckout(PaymentGateway stripe)',
  gateway: 'PlainCheckout(PaymentGateway gateway)',
  qualifier: 'QualifiedCheckout(@Qualifier("stripe") PaymentGateway gateway)',
};

const QUALIFIED =
  '@Qualifier narrows the candidates before anything else is compared. That leaves only stripe, so it does not matter whether another bean is primary.';

const EXPLANATIONS: Record<`${Primary}-${Asks}`, string> = {
  'plain-stripe':
    'Two beans match the type and neither is primary, so Spring compares the parameter name with the bean names. stripe matches. Rename the parameter and the application stops starting.',
  'plain-gateway':
    'Two beans match the type and nothing says which one. gateway is not the name of either, so Spring refuses to guess and the application does not start.',
  'plain-qualifier': QUALIFIED,
  'primary-stripe':
    '@Primary is checked before the parameter name. The name only breaks a tie when no candidate is primary. The code reads as if it asked for Stripe, and every payment goes to PayPal.',
  'primary-gateway':
    'Two beans match the type and paypal is primary: the default of the two. The parameter name is not needed.',
  'primary-qualifier': QUALIFIED,
};

interface Result {
  readonly guess: string;
  readonly chosen: string | null;
  readonly error: string | null;
  readonly explanation: string;
}

@Component({
  selector: 'app-two-beans-of-one-type',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './two-beans-of-one-type.html',
  styleUrls: ['../../lesson/lesson.css', './two-beans-of-one-type.css'],
})
export class TwoBeansOfOneType {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly choices = ['stripe', 'paypal', 'It does not start'];
  protected readonly primaryOptions = PRIMARY;
  protected readonly asksOptions = ASKS;
  protected readonly beans = ['stripe', 'paypal'];
  protected readonly springBoot = recording.springBoot;
  protected readonly greetersCode = recording.greeters;
  protected readonly greetControllerCode = recording.greetController;

  protected readonly primary = signal<Primary>('primary');
  protected readonly asks = signal<Asks>('stripe');
  protected readonly guess = signal<string | null>(null);
  protected readonly result = signal<Result | null>(null);

  protected readonly gatewaysCode = computed(() => recording.gateways[this.primary()]);
  protected readonly checkoutCode = computed(() => recording.checkouts[this.asks()]);
  protected readonly parameter = computed(() => PARAMETERS[this.asks()]);
  protected readonly signature = computed(
    () => ASKS.find((option) => option.value === this.asks())?.label,
  );

  protected choosePrimary(primary: Primary): void {
    this.primary.set(primary);
    this.reset();
  }

  protected chooseAsks(asks: Asks): void {
    this.asks.set(asks);
    this.reset();
  }

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    const key = `${this.primary()}-${this.asks()}` as const;
    this.result.set({ guess, ...recording.runs[key], explanation: EXPLANATIONS[key] });
    this.progress.complete(this.slug());
  }

  private reset(): void {
    this.guess.set(null);
    this.result.set(null);
  }
}

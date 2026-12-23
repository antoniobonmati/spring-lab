import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Wiring = keyof typeof recording.code;
type Allowed = 'default' | 'allowed';

/** One startup: what Spring did, and why it stopped if it did. */
interface Start {
  readonly steps: readonly { readonly bean: string; readonly event: string }[];
  readonly started: boolean;
  readonly error: string | null;
}

const WIRINGS: readonly SettingOption<Wiring>[] = [
  { value: 'constructors', label: 'both in the constructor' },
  { value: 'fields', label: 'both in an @Autowired field' },
  { value: 'mixed', label: 'one constructor, one field' },
];

const SETTINGS: readonly SettingOption<Allowed>[] = [
  { value: 'default', label: 'false', note: 'the default' },
  { value: 'allowed', label: 'true' },
];

// How OrderService and InvoiceService ask for each other.
const NEEDS: Record<Wiring, readonly [string, string]> = {
  constructors: ['constructor', 'constructor'],
  fields: ['field', 'field'],
  mixed: ['constructor', 'field'],
};

const MARKS: Record<Wiring, readonly [string, string]> = {
  constructors: ['OrderService(InvoiceService invoices)', 'InvoiceService(OrderService orders)'],
  fields: ['@Autowired', '@Autowired'],
  mixed: ['OrderService(InvoiceService invoices)', '@Autowired'],
};

const NEITHER =
  'Neither object can exist first: each constructor needs the other one. There is nothing to hand out unfinished, so no setting helps.';

const EXPLANATIONS: Record<`${Wiring}-${Allowed}`, string> = {
  'constructors-default': NEITHER,
  'constructors-allowed': NEITHER,
  'fields-default':
    'Both objects can be made, and plain Spring would join them afterwards. Spring Boot refuses by default: spring.main.allow-circular-references is false, so a field is no way out.',
  'fields-allowed':
    'Spring makes the first object, hands it out before its field is filled, and finishes it later. Either object can be that first one, so it works in either order.',
  'mixed-default':
    'One field is not enough. By default Spring Boot hands out no unfinished bean, so whichever goes first, the cycle stops it.',
  'mixed-allowed':
    'Only an object that exists can be handed out unfinished. InvoiceService exists before it needs anything. OrderService cannot exist until it has an InvoiceService. So the same two classes start or fail on the order of creation.',
};

const EVENTS: Record<string, (bean: string) => string> = {
  started: (bean) => `Spring starts ${bean}`,
  exists: (bean) => `${bean} object exists`,
  ready: (bean) => `${bean} is ready`,
};

const STARTS = 'It starts';
const NEVER = 'It does not start';
const DEPENDS = 'It depends on which is created first';

interface Result {
  readonly guess: string;
  readonly answer: string;
  readonly explanation: string;
}

@Component({
  selector: 'app-beans-that-need-each-other',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './beans-that-need-each-other.html',
  styleUrls: ['../../lesson/lesson.css', './beans-that-need-each-other.css'],
})
export class BeansThatNeedEachOther {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly choices = [STARTS, NEVER, DEPENDS];
  protected readonly wirings = WIRINGS;
  protected readonly settings = SETTINGS;
  protected readonly springBoot = recording.springBoot;
  protected readonly lazyOrderCode = recording.lazyOrder;
  protected readonly lazyInvoiceCode = recording.lazyInvoice;
  protected readonly orderControllerCode = recording.orderController;

  protected readonly wiring = signal<Wiring>('mixed');
  protected readonly allowed = signal<Allowed>('allowed');
  protected readonly guess = signal<string | null>(null);
  protected readonly result = signal<Result | null>(null);

  protected readonly needs = computed(() => NEEDS[this.wiring()]);
  protected readonly code = computed(() => recording.code[this.wiring()]);
  protected readonly marks = computed(() => MARKS[this.wiring()]);

  private readonly combination = computed(() => `${this.wiring()}-${this.allowed()}` as const);

  // The two startups, one for each bean Spring may create first. Unknown until the run.
  protected readonly starts = computed(() => {
    const run = this.result() && this.recorded();
    return [
      { first: 'OrderService', start: run?.orderFirst },
      { first: 'InvoiceService', start: run?.invoiceFirst },
    ].map(({ first, start }) => ({
      first,
      start,
      steps: start?.steps.map(({ bean, event }) => ({ bean, text: EVENTS[event](bean) })) ?? [
        { bean: '', text: '?' },
      ],
    }));
  });

  protected chooseWiring(wiring: Wiring): void {
    this.wiring.set(wiring);
    this.reset();
  }

  protected chooseAllowed(allowed: Allowed): void {
    this.allowed.set(allowed);
    this.reset();
  }

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    const { orderFirst, invoiceFirst } = this.recorded();
    const answer =
      orderFirst.started !== invoiceFirst.started ? DEPENDS : orderFirst.started ? STARTS : NEVER;
    this.result.set({ guess, answer, explanation: EXPLANATIONS[this.combination()] });
    this.progress.complete(this.slug());
  }

  private recorded(): { orderFirst: Start; invoiceFirst: Start } {
    return recording.runs[this.combination()];
  }

  private reset(): void {
    this.guess.set(null);
    this.result.set(null);
  }
}

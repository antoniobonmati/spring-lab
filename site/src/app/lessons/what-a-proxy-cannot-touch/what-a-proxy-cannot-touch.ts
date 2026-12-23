import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Method = keyof typeof recording.runs;

const METHODS: readonly SettingOption<Method>[] = [
  { value: 'currency', label: 'currency()', note: 'returns the field' },
  { value: 'finalCurrency', label: 'finalCurrency()', note: 'final, returns the field' },
  { value: 'finalPrice', label: 'finalPrice()', note: 'final, asks the Rates bean' },
];

const NPE = 'a NullPointerException';

const EXPLANATIONS: Record<Method, string> = {
  currency:
    'The proxy overrides this method. It begins the transaction and calls the same method on your object, where the field was set by your constructor.',
  finalCurrency:
    'A final method cannot be overridden, so nothing forwards the call: it runs on the proxy itself. No constructor ran for the proxy, so its field is empty. You get null, with no error and no transaction.',
  finalPrice:
    'The method runs on the proxy, where the injected Rates bean was never set. The field your constructor filled lives in another object. The failure looks like broken injection, and the cause is one word: final.',
};

/** What the caller got, in the words of the choices. */
function got(run: { readonly answer: string | null; readonly error: string | null }): string {
  return run.error ? NPE : (run.answer ?? 'null');
}

interface Result {
  readonly guess: string;
  readonly answer: string;
  readonly explanation: string;
}

@Component({
  selector: 'app-what-a-proxy-cannot-touch',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './what-a-proxy-cannot-touch.html',
  styleUrls: ['../../lesson/lesson.css', './what-a-proxy-cannot-touch.css'],
})
export class WhatAProxyCannotTouch {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly choices = ['EUR', '3 EUR', 'null', NPE];
  protected readonly methods = METHODS;
  protected readonly springBoot = recording.springBoot;
  protected readonly priceListCode = recording.priceList;
  protected readonly fixedCode = recording.fixed;
  protected readonly runnerCode = recording.runner;

  protected readonly method = signal<Method>('finalCurrency');
  protected readonly guess = signal<string | null>(null);
  protected readonly result = signal<Result | null>(null);

  // The piece of the code that was called.
  protected readonly mark = computed(() => `${this.method()}()`);
  // What the run showed, or nothing before it.
  protected readonly seen = computed(() => this.result() && recording.runs[this.method()]);

  protected readonly objects = computed(() => {
    const seen = this.seen();
    return [
      {
        name: 'The proxy, which you inject',
        type: 'PriceList$$SpringCGLIB',
        fields: recording.proxy,
      },
      { name: 'Your object, behind it', type: 'PriceList', fields: recording.target },
    ].map(({ name, type, fields }) => ({
      name,
      type,
      ran: seen?.ranIn === type,
      fields: [
        { field: 'currency', value: seen ? (fields.currency ?? 'null') : '?' },
        { field: 'rates', value: seen ? (fields.rates ?? 'null') : '?' },
      ],
    }));
  });

  protected choose(method: Method): void {
    this.method.set(method);
    this.guess.set(null);
    this.result.set(null);
  }

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    const answer = got(recording.runs[this.method()]);
    this.result.set({ guess, answer, explanation: EXPLANATIONS[this.method()] });
    this.progress.complete(this.slug());
  }
}

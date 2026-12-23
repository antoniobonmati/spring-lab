import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Token = keyof typeof recording.runs;
type Config = 'keysOnly' | 'checked';

const TOKENS: readonly SettingOption<Token>[] = [
  { value: 'asIssued', label: 'Ana’s token, as issued' },
  { value: 'changed', label: 'her token, with the name changed to ben' },
  { value: 'otherKey', label: 'the same claims, signed by somebody else' },
  { value: 'expiredJustNow', label: 'one that expired 30 seconds ago' },
  { value: 'expired', label: 'one that expired 5 minutes ago' },
  { value: 'noExpiry', label: 'one with no expiry time' },
  { value: 'otherAudience', label: 'one issued for the payroll API' },
];

const CONFIGS: readonly SettingOption<Config>[] = [
  { value: 'keysOnly', label: 'where the keys are' },
  { value: 'checked', label: 'the keys, the issuer and the audience' },
];

const SIGNED: Partial<Record<Token, string>> = {
  changed: 'changed after signing',
  otherKey: 'signed with somebody else’s key',
};

const EXPLANATIONS: Record<Token, Record<Config, string>> = (() => {
  const both = (text: string) => ({ keysOnly: text, checked: text });
  return {
    asIssued: both(
      'The signature fits the published key and the time is right. The API asks no database and no sign-in server: it believes what the token says.',
    ),
    changed: both(
      'The signature covers the claims. Change one character and it no longer fits, so nobody can swap the name.',
    ),
    otherKey: both(
      'The right claims, signed with the wrong key. Only whoever holds the private key can make a token that the published key accepts.',
    ),
    expiredJustNow: both(
      'Spring allows 60 seconds of grace, for machines whose clocks differ. An expiry time is not a sharp edge.',
    ),
    expired: both('Past the 60 seconds of grace, the token is refused.'),
    noExpiry: both(
      'Spring refuses a token that has expired, not one that never does. Nothing here asks for an exp claim, so this one works for ever, unless you require it.',
    ),
    otherAudience: {
      keysOnly:
        'The signature is good, because the same sign-in server signed it. Nothing was told which audience is yours, so a token meant for the payroll API opens the shop too.',
      checked:
        'audiences says who this API is. The token is genuine, but it was made for somebody else.',
    },
  };
})();

const OUTCOMES = ['Accepted', 'Refused'] as const;
type Outcome = (typeof OUTCOMES)[number];

const outcomeOf = (token: Token, config: Config): Outcome =>
  OUTCOMES[recording.runs[token][config].status === 200 ? 0 : 1];

@Component({
  selector: 'app-what-a-token-proves',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './what-a-token-proves.html',
  styleUrls: ['../../lesson/lesson.css', './what-a-token-proves.css'],
})
export class WhatATokenProves {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly recording = recording;
  protected readonly tokens = TOKENS;
  protected readonly configs = CONFIGS;
  protected readonly outcomes = OUTCOMES;

  protected readonly token = signal<Token>('expiredJustNow');
  protected readonly config = signal<Config>('keysOnly');
  protected readonly guess = signal<Outcome | null>(null);
  /** What the visitor predicted for the run they are looking at. */
  protected readonly predicted = signal<Outcome | null>(null);

  protected readonly properties = computed(() => recording[this.config()]);
  protected readonly explanation = computed(() => EXPLANATIONS[this.token()][this.config()]);
  protected readonly claims = computed(() =>
    Object.entries(recording.runs[this.token()].claims).map(([name, value]) => ({ name, value })),
  );
  protected readonly expires = computed(() => recording.runs[this.token()].expires);
  protected readonly signed = computed(
    () => SIGNED[this.token()] ?? 'signed with the sign-in server’s key',
  );
  protected readonly answer = computed(() =>
    this.predicted() === null ? null : recording.runs[this.token()][this.config()],
  );

  protected readonly verdict = computed(() => {
    const predicted = this.predicted();
    if (!predicted) return '';
    const outcome = outcomeOf(this.token(), this.config());
    const fact = `it is ${outcome.toLowerCase()}`;
    return predicted === outcome
      ? `Right: ${fact}.`
      : `You said ${predicted.toLowerCase()}. It is ${outcome.toLowerCase()}.`;
  });

  protected chooseToken(token: Token): void {
    this.token.set(token);
    this.forget();
  }

  protected chooseConfig(config: Config): void {
    this.config.set(config);
    this.forget();
  }

  private forget(): void {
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

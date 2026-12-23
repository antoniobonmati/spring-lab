import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Knows = keyof typeof recording.runs;
type Protection = keyof (typeof recording.runs)[Knows];

const KNOWS: readonly SettingOption<Knows>[] = [
  { value: 'basic', label: 'name and password on every request (HTTP Basic)' },
  { value: 'cookie', label: 'a session cookie, after a sign-in page' },
  { value: 'token', label: 'a token that its own page adds (Bearer)' },
];

const PROTECTION: readonly SettingOption<Protection>[] = [
  { value: 'off', label: 'turned off' },
  { value: 'on', label: 'on, as Spring Security starts' },
];

/** The line of each bank's rules that says how it knows her. */
const SIGN_IN: Record<Knows, string> = {
  basic: 'http.httpBasic(Customizer.withDefaults());',
  cookie: 'http.formLogin(Customizer.withDefaults());',
  token: 'http.oauth2ResourceServer(server -> server.jwt(Customizer.withDefaults()));',
};

const OUTCOMES = ['The money goes', 'It is refused'] as const;
type Outcome = (typeof OUTCOMES)[number];

const EXPLANATIONS: Record<Knows, Record<Protection, string>> = {
  basic: {
    off: 'The bank sets no cookie, and the money still goes. Ana typed her password at her browser’s own prompt once. The browser remembers it for that address and adds it by itself, also to a request that another page made. Having no cookie does not make you safe. What matters is whether the browser adds proof of who she is without being asked.',
    on: 'The browser still adds her password, and it is not enough: the request has no CSRF token, so Spring Security answers 403 before the controller runs. Leave the protection on when browsers sign in with HTTP Basic.',
  },
  cookie: {
    off: 'The bank knows Ana by the cookie of her session, and a browser adds it to a request for the bank, whoever’s page made it. To the bank this looks exactly like its own form. The request even says Origin: http://evil.example, and nothing here looks at that.',
    on: 'Every POST now needs a token that the bank gave to its own page and keeps in Ana’s session. The other page can make her browser send the request, but it cannot read the bank’s pages, so it has no token: 403, before the controller runs.',
  },
  token: {
    off: 'The bank wants an Authorization: Bearer header, and a browser never adds one by itself: the bank’s own page does it. The forged request arrives from nobody: 401. For this bank, turning the protection off opens nothing.',
    on: 'Refused, and earlier: the request carries no CSRF token, and that is checked before anybody asks who is calling, so the answer is 403, not 401. A request that does carry a bearer token skips the check, so the protection costs the bank’s own page nothing.',
  },
};

const REASONS: Record<number, string> = { 200: 'OK', 401: 'Unauthorized', 403: 'Forbidden' };

const outcomeOf = (knows: Knows, protection: Protection): Outcome => {
  const run = recording.runs[knows][protection];
  return OUTCOMES[run.balance < run.before ? 0 : 1];
};

@Component({
  selector: 'app-why-csrf-exists',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './why-csrf-exists.html',
  styleUrls: ['../../lesson/lesson.css', './why-csrf-exists.css'],
})
export class WhyCsrfExists {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly recording = recording;
  protected readonly ways = KNOWS;
  protected readonly protections = PROTECTION;
  protected readonly outcomes = OUTCOMES;

  protected readonly knows = signal<Knows>('basic');
  protected readonly protection = signal<Protection>('off');
  protected readonly guess = signal<Outcome | null>(null);
  /** What the visitor predicted for the run they are looking at. */
  protected readonly predicted = signal<Outcome | null>(null);

  protected readonly signIn = computed(() => SIGN_IN[this.knows()]);
  protected readonly explanation = computed(() => EXPLANATIONS[this.knows()][this.protection()]);

  /** What happened to the forged request. Only Ana's money before it is known before the run. */
  protected readonly happened = computed(() => {
    const run = recording.runs[this.knows()][this.protection()];
    const ran = this.predicted() !== null;
    return {
      added: ran ? run.added || 'nothing' : '?',
      status: ran ? `${run.status} ${REASONS[run.status]}` : '?',
      money: `${run.before} € → ${ran ? `${run.balance} €` : '?'}`,
      gone: ran && run.balance < run.before,
      kept: ran && run.balance === run.before,
    };
  });

  protected readonly verdict = computed(() => {
    const predicted = this.predicted();
    if (!predicted) return '';
    const outcome = outcomeOf(this.knows(), this.protection());
    return predicted === outcome
      ? `Right: ${outcome.toLowerCase()}.`
      : `You said ${predicted.toLowerCase()}. ${outcome}.`;
  });

  protected chooseKnows(knows: Knows): void {
    this.knows.set(knows);
    this.askAgain();
  }

  protected chooseProtection(protection: Protection): void {
    this.protection.set(protection);
    this.askAgain();
  }

  protected replay(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.predicted.set(guess);
    this.progress.complete(this.slug());
  }

  private askAgain(): void {
    this.guess.set(null);
    this.predicted.set(null);
  }
}

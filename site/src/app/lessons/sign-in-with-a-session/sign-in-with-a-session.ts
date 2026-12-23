import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Event = keyof typeof recording.runs;

const EVENTS: readonly SettingOption<Event>[] = [
  { value: 'nothing', label: 'nothing happens' },
  { value: 'signOut', label: 'Ana signs out' },
  { value: 'restart', label: 'the application is restarted' },
];

const HAPPENS: Record<Event, string> = {
  nothing: '',
  signOut: 'Ana signs out',
  restart: 'The application is restarted',
};

const OUTCOMES = ['Her name', 'The sign-in page'] as const;
type Outcome = (typeof OUTCOMES)[number];

const EXPLANATIONS: Record<Event, string> = {
  nothing:
    'The password travelled once, at sign-in. Spring keeps who signed in in a session, in the application’s memory, and gives the browser its random id in a cookie. Each request brings the id.',
  signOut:
    'Signing out deletes the session in the application. A browser that still sends the old id opens nothing with it.',
  restart:
    'The sessions lived in the memory of the application that stopped. The new one has never seen this id. Every release signs everybody out.',
};

interface Answer {
  readonly status: number;
  readonly body: string | null;
  readonly to: string | null;
}

const told = ({ status, body, to }: Answer) => `${status} ${to ? `to ${to}` : body}`;

const outcomeOf = (event: Event): Outcome =>
  OUTCOMES[recording.runs[event].after.status === 200 ? 0 : 1];

@Component({
  selector: 'app-sign-in-with-a-session',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './sign-in-with-a-session.html',
  styleUrls: ['../../lesson/lesson.css', './sign-in-with-a-session.css'],
})
export class SignInWithASession {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly recording = recording;
  protected readonly events = EVENTS;
  protected readonly outcomes = OUTCOMES;

  protected readonly event = signal<Event>('nothing');
  protected readonly guess = signal<Outcome | null>(null);
  /** What the visitor predicted for the run they are looking at. */
  protected readonly predicted = signal<Outcome | null>(null);

  protected readonly explanation = computed(() => EXPLANATIONS[this.event()]);
  private readonly ran = computed(() => this.predicted() !== null);

  /** How many sessions the application holds, before and after what happens. */
  protected readonly held = computed(() => {
    const run = recording.runs[this.event()];
    return this.ran() ? run.heldAfter : run.held;
  });

  /** Ana's requests. The sign-in is known; what comes after it, only once run. */
  protected readonly steps = computed(() => {
    const { before, signIn, signedIn, after } = recording.runs[this.event()];
    const last = 'GET /me, the same cookie';
    return [
      `GET /me, no cookie → ${told(before)}`,
      `POST /login, name and password → ${told(signIn)}, with a cookie`,
      `GET /me, the cookie → ${told(signedIn)}`,
      ...(this.ran() && HAPPENS[this.event()] ? [HAPPENS[this.event()]] : []),
      `${last} → ${this.ran() ? told(after) : '?'}`,
    ];
  });

  protected readonly verdict = computed(() => {
    const predicted = this.predicted();
    if (!predicted) return '';
    const outcome = outcomeOf(this.event());
    const fact = `she gets ${outcome.toLowerCase()}`;
    return predicted === outcome
      ? `Right: ${fact}.`
      : `You said “${predicted}”. ${fact.replace('she', 'She')}.`;
  });

  protected choose(event: Event): void {
    this.event.set(event);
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

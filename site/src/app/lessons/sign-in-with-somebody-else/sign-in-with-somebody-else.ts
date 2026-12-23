import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type SigningOut = keyof typeof recording.runs;
type Hop = (typeof recording.runs)[SigningOut]['signIn'][number];

const WAYS: readonly SettingOption<SigningOut>[] = [
  { value: 'default', label: 'what Spring Security does by itself' },
  { value: 'everywhere', label: 'also sends her to the sign-in server' },
];

const OUTCOMES = ['Yes, she is asked', 'No, she walks in'] as const;
type Outcome = (typeof OUTCOMES)[number];

const EXPLANATIONS: Record<SigningOut, string> = {
  default:
    'She has two sessions, one at the shop and one at the sign-in server. Signing out of the shop ends only the shop’s. The next time, the shop sends her to the sign-in server, which still knows her and sends her straight back. On a shared computer, the next person walks in as Ana.',
  everywhere:
    'After ending its own session, the shop sends her browser to the sign-in server’s sign-out address, naming the token it got for her. Both forget her, so the next visit asks for the password.',
};

const hop = ({ app, from, request, sent }: Hop) => ({
  from,
  to: app,
  request,
  password: sent.includes('password'),
});

const outcomeOf = (way: SigningOut): Outcome => OUTCOMES[recording.runs[way].askedAgain ? 0 : 1];

@Component({
  selector: 'app-sign-in-with-somebody-else',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './sign-in-with-somebody-else.html',
  styleUrls: ['../../lesson/lesson.css', './sign-in-with-somebody-else.css'],
})
export class SignInWithSomebodyElse {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly recording = recording;
  protected readonly ways = WAYS;
  protected readonly outcomes = OUTCOMES;

  protected readonly way = signal<SigningOut>('default');
  protected readonly guess = signal<Outcome | null>(null);
  /** What the visitor predicted for the run they are looking at. */
  protected readonly predicted = signal<Outcome | null>(null);

  protected readonly explanation = computed(() => EXPLANATIONS[this.way()]);
  private readonly ran = computed(() => this.predicted() !== null);

  /** The requests of each part. How she signs in is known; the rest, only once run. */
  protected readonly phases = computed(() => {
    const run = recording.runs[this.way()];
    const after = (hops: Hop[]) => (this.ran() ? hops.map(hop) : []);
    return [
      { id: 'signIn', title: 'Ana opens /account and signs in', hops: run.signIn.map(hop) },
      { id: 'signOut', title: 'She signs out of the shop', hops: after(run.signOut) },
      { id: 'again', title: 'She opens /account again', hops: after(run.again) },
    ];
  });

  /** Who still remembers her after signing out. */
  protected readonly remembers = computed(() =>
    ['The shop', 'The sign-in server'].map((name, index) => ({
      name,
      knows: !this.ran()
        ? '?'
        : index === 1 && !recording.runs[this.way()].askedAgain
          ? 'still knows her'
          : 'forgot her',
    })),
  );

  protected readonly verdict = computed(() => {
    const predicted = this.predicted();
    if (!predicted) return '';
    const outcome = outcomeOf(this.way());
    return predicted === outcome
      ? `Right: ${outcome.toLowerCase()}.`
      : `You said ${predicted.toLowerCase()}. ${outcome}.`;
  });

  protected choose(way: SigningOut): void {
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

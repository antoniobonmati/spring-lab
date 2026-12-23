import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Pointcut = 'annotation' | 'within';
type Place = 'method' | 'class' | 'interface';
type Combination = keyof typeof recording.runs;

const POINTCUTS: readonly SettingOption<Pointcut>[] = [
  { value: 'annotation', label: '@annotation(Logged)' },
  { value: 'within', label: '@within(Logged)' },
];

const PLACES: readonly SettingOption<Place>[] = [
  { value: 'method', label: 'the place() method' },
  { value: 'class', label: 'the class' },
  { value: 'interface', label: 'place() in the interface' },
];

const INTERFACE =
  'The pointcut reads your class, and the annotation is not there: a method that implements an interface does not inherit its annotations. Nothing matches, so there is not even a proxy.';

const EXPLANATIONS: Record<Combination, string> = {
  'annotation-method':
    '@annotation matches a method that carries the annotation, and place() does. cancel() does not.',
  'annotation-class':
    '@annotation looks at methods, never at their class. No method of this class is marked, so nothing matches and Spring does not even make a proxy.',
  'annotation-interface': INTERFACE,
  'within-method':
    '@within looks at the class, never at its methods. The class is not marked, so nothing matches and Spring does not even make a proxy.',
  'within-class':
    '@within matches every method declared in a marked class, so both calls are logged.',
  'within-interface': INTERFACE,
};

interface Result {
  readonly guess: number;
  readonly logged: number;
  readonly explanation: string;
}

@Component({
  selector: 'app-write-your-own-aspect',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './write-your-own-aspect.html',
  styleUrls: ['../../lesson/lesson.css', './write-your-own-aspect.css'],
})
export class WriteYourOwnAspect {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly choices = [0, 1, 2];
  protected readonly pointcuts = POINTCUTS;
  protected readonly places = PLACES;
  protected readonly springBoot = recording.springBoot;
  protected readonly loggedCode = recording.logged;
  protected readonly bothCode = recording.both;
  protected readonly methodCode = recording.method;
  protected readonly classCode = recording.class;

  protected readonly pointcut = signal<Pointcut>('annotation');
  protected readonly place = signal<Place>('class');
  protected readonly guess = signal<number | null>(null);
  protected readonly result = signal<Result | null>(null);
  // The combinations run so far fill the table.
  private readonly ran = signal<ReadonlySet<Combination>>(new Set());

  private readonly combination = computed((): Combination => `${this.pointcut()}-${this.place()}`);
  protected readonly aspectCode = computed(() => recording[this.pointcut()]);
  protected readonly serviceCode = computed(() => recording[this.place()]);

  private readonly seen = computed(() => this.result() && recording.runs[this.combination()]);
  protected readonly proxy = computed(() => {
    const seen = this.seen();
    return seen ? (seen.proxied ? 'a proxy' : 'your object, with no proxy') : '?';
  });
  protected readonly calls = computed(() => {
    // The JSON import types an empty list as never[].
    const logged: readonly string[] | undefined = this.seen()?.logged;
    return ['place()', 'cancel()'].map((name) => {
      const state = !logged ? 'unknown' : logged.includes(`logged ${name}`) ? 'logged' : 'silent';
      return { name, state };
    });
  });

  protected readonly table = computed(() =>
    PLACES.map((place) => ({
      place: place.label,
      cells: POINTCUTS.map((pointcut) => {
        const combination: Combination = `${pointcut.value}-${place.value}`;
        return {
          count: this.ran().has(combination) ? recording.runs[combination].logged.length : '?',
          current: combination === this.combination(),
        };
      }),
    })),
  );

  protected choosePointcut(pointcut: Pointcut): void {
    this.pointcut.set(pointcut);
    this.reset();
  }

  protected choosePlace(place: Place): void {
    this.place.set(place);
    this.reset();
  }

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    const combination = this.combination();
    const logged = recording.runs[combination].logged.length;
    this.result.set({ guess, logged, explanation: EXPLANATIONS[combination] });
    this.ran.update((ran) => new Set(ran).add(combination));
    this.progress.complete(this.slug());
  }

  private reset(): void {
    this.guess.set(null);
    this.result.set(null);
  }
}

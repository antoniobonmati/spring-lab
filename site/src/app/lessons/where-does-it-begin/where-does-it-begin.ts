import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Path = keyof typeof recording.runs;

const PATHS: readonly SettingOption<Path>[] = [
  { value: 'directly', label: 'is @Transactional and saves' },
  { value: 'sameClass', label: 'calls a @Transactional enrol of its own class' },
  { value: 'annotated', label: 'is @Transactional too, then calls it' },
  { value: 'otherBean', label: 'calls a @Transactional enrol of another bean' },
];

const CODE: Record<Path, readonly { readonly code: string; readonly mark: string }[]> = {
  directly: [{ code: recording.directly, mark: '@Transactional' }],
  sameClass: [{ code: recording.sameClass, mark: 'enrol(student);' }],
  annotated: [{ code: recording.annotated, mark: 'enrol(student);' }],
  otherBean: [
    { code: recording.otherBean, mark: 'enroller.enrol(student);' },
    { code: recording.enroller, mark: '@Transactional' },
  ],
};

const OUTCOMES = ['At signUp', 'At enrol', 'Nowhere'] as const;
type Outcome = (typeof OUTCOMES)[number];

const PHRASES: Record<Outcome, string> = {
  'At signUp': 'the transaction began at signUp',
  'At enrol': 'the transaction began at enrol',
  Nowhere: 'no transaction began',
};

const EXPLANATIONS: Record<Path, string> = {
  directly:
    'The controller calls through the proxy that Spring puts around your bean. The proxy begins the transaction, so the failed invoice takes the enrolment with it.',
  sameClass:
    'enrol has the annotation, but the call comes from inside the same object. It never passes the proxy, so nobody reads the annotation. The insert is saved at once, and stays.',
  annotated:
    'The controller’s call passes the proxy, which begins at signUp. The call to enrol still skips the proxy, but it does not matter: the transaction is already open.',
  otherBean:
    'enrol is in another bean, so the call goes to that bean’s proxy, which begins the transaction there. signUp itself runs without one.',
};

function outcomeOf(path: Path): Outcome {
  const began = recording.runs[path].began;
  if (!began) return 'Nowhere';
  return began.endsWith('.enrol') ? 'At enrol' : 'At signUp';
}

@Component({
  selector: 'app-where-does-it-begin',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './where-does-it-begin.html',
  styleUrls: ['../../lesson/lesson.css', './where-does-it-begin.css'],
})
export class WhereDoesItBegin {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly recording = recording;
  protected readonly paths = PATHS;
  protected readonly outcomes = OUTCOMES;

  protected readonly path = signal<Path>('directly');
  protected readonly guess = signal<Outcome | null>(null);
  /** What the visitor predicted for the run they are looking at. */
  protected readonly predicted = signal<Outcome | null>(null);

  protected readonly code = computed(() => CODE[this.path()]);
  protected readonly explanation = computed(() => EXPLANATIONS[this.path()]);
  protected readonly run = computed(() =>
    this.predicted() === null ? null : recording.runs[this.path()],
  );

  /** The calls before the proxy began a transaction, and the ones inside it. */
  protected readonly calls = computed(() => {
    const path = this.run()?.path ?? ['SignUpController.signUp', '?'];
    const proxy = path.indexOf('proxy');
    return proxy < 0
      ? { before: path, inside: [] }
      : { before: path.slice(0, proxy), inside: path.slice(proxy + 1) };
  });

  protected readonly verdict = computed(() => {
    const predicted = this.predicted();
    if (!predicted) return '';
    const fact = PHRASES[outcomeOf(this.path())];
    return predicted === outcomeOf(this.path())
      ? `Right: ${fact}.`
      : `You said “${predicted}”. ${fact[0].toUpperCase()}${fact.slice(1)}.`;
  });

  protected choose(path: Path): void {
    this.path.set(path);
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

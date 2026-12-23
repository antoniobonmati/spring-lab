import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Way = keyof typeof recording.runs;

const WAYS: readonly SettingOption<Way>[] = [
  { value: 'proxy', label: 'proxyMode = TARGET_CLASS' },
  { value: 'provider', label: 'ObjectProvider<Draft>' },
  { value: 'lookup', label: 'a @Lookup method' },
];

const EXPLANATIONS: Record<Way, string> = {
  proxy:
    'The desk holds a proxy, not a draft. Each method call on the proxy asks the container for the bean, and a prototype answers with a new object. Each line went into a draft that nobody keeps, and size() asked an empty one.',
  provider:
    'getObject() asks the container once, and the method keeps the answer in a local variable. One write(), one draft: the object is new where you ask, not where you call.',
  lookup:
    'Spring made a subclass of LookupDesk and wrote newDraft() for you: it asks the container for a Draft. As with ObjectProvider, you get a new one each time your code asks.',
};

// The piece that makes each way: a line of the declaration, or of the desk.
const DECLARATION_MARKS: Record<Way, string> = {
  proxy: 'proxyMode = ScopedProxyMode.TARGET_CLASS',
  provider: '',
  lookup: '',
};

const DESK_MARKS: Record<Way, string> = {
  proxy: '',
  provider: 'drafts.getObject()',
  lookup: '@Lookup',
};

interface Result {
  readonly guess: number;
  readonly returned: number;
  readonly explanation: string;
}

@Component({
  selector: 'app-a-fresh-object-every-time',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './a-fresh-object-every-time.html',
  styleUrls: ['../../lesson/lesson.css', './a-fresh-object-every-time.css'],
})
export class AFreshObjectEveryTime {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly choices = [0, 1, 2];
  protected readonly ways = WAYS;
  protected readonly springBoot = recording.springBoot;
  protected readonly draftCode = recording.draft;
  protected readonly noteCode = recording.note;
  protected readonly noteControllerCode = recording.noteController;

  protected readonly way = signal<Way>('proxy');
  protected readonly guess = signal<number | null>(null);
  protected readonly result = signal<Result | null>(null);

  protected readonly recorded = computed(() => recording.runs[this.way()]);
  protected readonly declarationMark = computed(() => DECLARATION_MARKS[this.way()]);
  protected readonly deskMark = computed(() => DESK_MARKS[this.way()]);

  // The two calls of write(), each with the drafts it used. No draft is shown before the run.
  protected readonly writes = computed(() => {
    const run = this.result() && this.recorded();
    const drafts = (run?.drafts ?? []).map((calls, index) => ({
      number: index + 1,
      calls,
      lines: calls.filter((call) => call.startsWith('add(')).length,
    }));
    const each = drafts.length / 2;
    return ['First', 'Second'].map((name, turn) => ({
      name,
      drafts: drafts.slice(turn * each, (turn + 1) * each),
      returned: run?.returned[turn] ?? '?',
    }));
  });

  protected choose(way: Way): void {
    this.way.set(way);
    this.guess.set(null);
    this.result.set(null);
  }

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    // Both calls of write() returned the same.
    const returned = this.recorded().returned[0];
    this.result.set({ guess, returned, explanation: EXPLANATIONS[this.way()] });
    this.progress.complete(this.slug());
  }
}

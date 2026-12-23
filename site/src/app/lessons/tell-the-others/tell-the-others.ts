import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type From = keyof typeof recording.runs;
type Moment = (typeof recording.runs)[From]['moments'][number];

const PUBLISHERS: readonly SettingOption<From>[] = [
  { value: 'postConstruct', label: '@PostConstruct in RatesLoader' },
  { value: 'runner', label: 'an ApplicationRunner' },
];

const EXPLANATIONS: Record<From, string> = {
  postConstruct:
    'publishEvent() calls the listeners that exist at that moment. A bean that implements ApplicationListener is one from the start. An @EventListener method becomes one only after every bean has been made. PriceBoard was not a listener yet: the event passed it by, with no error and no warning.',
  runner:
    'A runner runs after the application has started. By then every @EventListener method is a listener, so both hear the event.',
};

const MARKS: Record<From, string> = {
  postConstruct: '@PostConstruct',
  runner: 'implements ApplicationRunner',
};

function text({ kind, who }: Moment): string {
  switch (kind) {
    case 'published':
      return `${who} publishes RatesLoaded`;
    case 'heard':
      return `${who} hears it`;
    case 'wired':
      return 'Every bean is made. Now @EventListener methods are listeners';
    default:
      return 'The application has started';
  }
}

interface Result {
  readonly guess: number;
  readonly heard: number;
  readonly explanation: string;
}

@Component({
  selector: 'app-tell-the-others',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './tell-the-others.html',
  styleUrls: ['../../lesson/lesson.css', './tell-the-others.css'],
})
export class TellTheOthers {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly choices = [0, 1, 2];
  protected readonly publishers = PUBLISHERS;
  protected readonly springBoot = recording.springBoot;
  protected readonly eventCode = recording.event;
  protected readonly runnerCode = recording.runner;
  protected readonly annotatedCode = recording.annotated;
  protected readonly interfaceCode = recording.interface;

  protected readonly from = signal<From>('postConstruct');
  protected readonly guess = signal<number | null>(null);
  protected readonly result = signal<Result | null>(null);

  protected readonly publisherCode = computed(() => recording[this.from()]);
  protected readonly mark = computed(() => MARKS[this.from()]);
  // What the run showed, or nothing before it.
  private readonly seen = computed(() => (this.result() ? recording.runs[this.from()] : null));
  protected readonly moments = computed(
    () =>
      this.seen()?.moments.map((moment) => ({
        kind: moment.kind,
        text: text(moment),
        early: moment.kind === 'published' && !moment.listening,
      })) ?? [],
  );
  protected readonly listeners = computed(() =>
    [
      { name: 'AuditLog', how: 'implements ApplicationListener' },
      { name: 'PriceBoard', how: '@EventListener' },
    ].map((listener) => ({ ...listener, heard: this.seen()?.heard.includes(listener.name) })),
  );

  protected choose(from: From): void {
    this.from.set(from);
    this.guess.set(null);
    this.result.set(null);
  }

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.result.set({
      guess,
      heard: recording.runs[this.from()].heard.length,
      explanation: EXPLANATIONS[this.from()],
    });
    this.progress.complete(this.slug());
  }
}

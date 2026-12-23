import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Declaration = keyof typeof recording.runs;

const DECLARATIONS: readonly SettingOption<Declaration>[] = [
  { value: 'bean', label: 'a @Bean method' },
  { value: 'keptOpen', label: '@Bean(destroyMethod = "")' },
  { value: 'imported', label: '@Import(MailClient.class)' },
];

const EXPLANATIONS: Record<Declaration, string> = {
  bean: 'You asked for nothing, but a @Bean method has a destroyMethod by default: "(inferred)". Spring looks at the object for a public close() and then a public shutdown(). The first one it finds is the only one it calls. stop() belongs to beans that implement Lifecycle.',
  keptOpen:
    'An empty destroyMethod turns the guessing off. The application stops and the client stays open: close it yourself, or let its owner do it.',
  imported:
    'The same class, and nothing closes it. Guessing the method is a habit of @Bean. A class registered with @Import or found by scanning is closed only if it says so, for example by implementing AutoCloseable.',
};

const LINES: Record<Declaration, string> = {
  bean: '@Bean',
  keptOpen: '@Bean(destroyMethod = "")',
  imported: '@Import(MailClient.class)',
};

// The methods of MailClient that only Spring could call: the application calls send().
const CLOSERS = ['close()', 'shutdown()', 'stop()'];

interface Result {
  readonly guess: string;
  readonly answer: string;
  readonly explanation: string;
}

@Component({
  selector: 'app-born-used-destroyed',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './born-used-destroyed.html',
  styleUrls: ['../../lesson/lesson.css', './born-used-destroyed.css'],
})
export class BornUsedDestroyed {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly choices = [
    'nothing',
    'close()',
    'close() and shutdown()',
    'close(), shutdown() and stop()',
  ];
  protected readonly declarations = DECLARATIONS;
  protected readonly springBoot = recording.springBoot;
  protected readonly clientCode = recording.client;
  protected readonly callbacks = recording.callbacks;
  protected readonly reportFileCode = recording.reportFile;
  protected readonly reportConfigCode = recording.reportConfig;

  protected readonly declaration = signal<Declaration>('bean');
  protected readonly guess = signal<string | null>(null);
  protected readonly result = signal<Result | null>(null);

  protected readonly configCode = computed(() => recording.runs[this.declaration()].config);
  protected readonly line = computed(() => LINES[this.declaration()]);

  // The three moments of the client's life, unknown until the run.
  protected readonly life = computed(() => {
    const run = this.result() && recording.runs[this.declaration()];
    const [constructed, ...used] = run?.running ?? ['?', '?'];
    const destroyed: readonly string[] = run?.stopping ?? ['?'];
    return [
      { name: 'born', title: 'Born', when: 'at startup', calls: [constructed] },
      { name: 'used', title: 'Used', when: 'while running', calls: used },
      {
        name: 'destroyed',
        title: 'Destroyed',
        when: 'at shutdown',
        calls: destroyed.length ? destroyed : ['nothing'],
      },
    ];
  });

  protected readonly never = computed(() => {
    if (!this.result()) return ['?'];
    const called: readonly string[] = recording.runs[this.declaration()].stopping;
    return CLOSERS.filter((method) => !called.includes(method));
  });

  protected choose(declaration: Declaration): void {
    this.declaration.set(declaration);
    this.guess.set(null);
    this.result.set(null);
  }

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    const declaration = this.declaration();
    const answer = recording.runs[declaration].stopping.join(' and ') || 'nothing';
    this.result.set({ guess, answer, explanation: EXPLANATIONS[declaration] });
    this.progress.complete(this.slug());
  }
}

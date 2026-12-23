import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Yours = keyof typeof recording.runs;

const YOURS: readonly SettingOption<Yours>[] = [
  { value: 'none', label: 'none' },
  { value: 'two', label: 'two: orders and reports' },
  { value: 'primary', label: 'two, and orders is @Primary' },
];

const EXPLANATIONS: Record<Yours, string> = {
  none: 'You declared no DataSource, so Spring Boot made one, and then a JdbcTemplate on top of it. Each comes from a class listed inside a jar, and each is guarded by conditions.',
  two: 'A JdbcTemplate needs one DataSource to use. With two and neither primary, Spring Boot will not choose for you: the condition fails and the bean is simply not there. The transaction manager goes the same way, and the application starts without a word.',
  primary:
    '@Primary gives the condition its one candidate, so Spring Boot makes a JdbcTemplate for orders. It makes none for reports.',
};

// The conditions in the order Spring Boot asks them: the run without beans of yours passes all.
const CONDITIONS = recording.runs.none.checks.map((check) => check.condition);

const TEMPLATE_LINE = 'org.springframework.boot.jdbc.autoconfigure.JdbcTemplateAutoConfiguration';

interface Result {
  readonly guess: number;
  readonly beans: number;
  readonly explanation: string;
}

@Component({
  selector: 'app-why-is-this-bean-here',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './why-is-this-bean-here.html',
  styleUrls: ['../../lesson/lesson.css', './why-is-this-bean-here.css'],
})
export class WhyIsThisBeanHere {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly choices = [0, 1, 2];
  protected readonly options = YOURS;
  protected readonly springBoot = recording.springBoot;
  protected readonly imports = recording.imports.join('\n');
  protected readonly templateLine = TEMPLATE_LINE;
  protected readonly primaryCode = recording.primary;
  protected readonly controllerCode = recording.controller;

  protected readonly yours = signal<Yours>('two');
  protected readonly guess = signal<number | null>(null);
  protected readonly result = signal<Result | null>(null);

  protected readonly code = computed(
    () => ({ none: recording.app, two: recording.two, primary: recording.primary })[this.yours()],
  );
  protected readonly dataSources = computed(() => recording.runs[this.yours()].dataSources);

  // Each condition with what the report said. Nothing is known before the run, and a condition
  // after a failed one is never asked.
  protected readonly checks = computed(() => {
    const run = this.result() && recording.runs[this.yours()];
    return CONDITIONS.map((condition) => {
      const check = run?.checks.find((item) => item.condition === condition);
      const state = !run ? 'unknown' : !check ? 'skipped' : check.matched ? 'ok' : 'failed';
      return { condition, state, message: check?.message ?? '' };
    });
  });

  protected readonly made = computed(() => {
    const run = this.result() && recording.runs[this.yours()];
    return {
      templates: run?.jdbcTemplates ?? '?',
      managers: run?.transactionManagers ?? '?',
    };
  });

  protected choose(yours: Yours): void {
    this.yours.set(yours);
    this.guess.set(null);
    this.result.set(null);
  }

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    const beans = recording.runs[this.yours()].jdbcTemplates;
    this.result.set({ guess, beans, explanation: EXPLANATIONS[this.yours()] });
    this.progress.complete(this.slug());
  }
}

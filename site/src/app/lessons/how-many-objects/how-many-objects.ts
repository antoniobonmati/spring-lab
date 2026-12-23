import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import {
  FRESH_PANEL_CODE,
  LEFT_PAGE_CODE,
  PANEL_CODE,
  RecordedRun,
  RIGHT_PAGE_CODE,
  RUNS,
  Scope,
  SCOPES,
  SPRING_BOOT,
  STORE_CODE,
  VISIT_COUNTER_CODE,
  WITHOUT_PROXY_CODE,
} from './recorded-run';

interface Result {
  readonly guess: number;
  readonly run: RecordedRun;
  readonly explanation: string;
}

const EXPLANATIONS: Record<Scope, string> = {
  singleton:
    'Spring created one CartStore at startup and gave it to both classes. Every request adds to that one cart, so the third visitor sees three apples and only added one.',
  prototype:
    'Spring creates a prototype each time something asks for it, and only CartPanel and CartHeader ask, once each, at startup. A new request asks for nothing. The panel fills its own cart while the header reads the other one, so it always shows 0.',
  request:
    'Each request gets its own CartStore, and the panel and the header share it. None existed at startup: Spring created each one when its request first used it.',
};

const SCOPE_OPTIONS: readonly SettingOption<Scope>[] = SCOPES.map((scope) => ({
  value: scope,
  label: scope,
  note: scope === 'singleton' ? 'the default' : undefined,
}));

// The line that sets each scope in the recorded code. A singleton needs none.
const SCOPE_LINES: Record<Scope, string> = {
  singleton: '',
  prototype: '@Scope("prototype")',
  request: '@RequestScope',
};

@Component({
  selector: 'app-how-many-objects',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './how-many-objects.html',
  styleUrls: ['../../lesson/lesson.css', './how-many-objects.css'],
})
export class HowManyObjects {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly scopes = SCOPE_OPTIONS;
  protected readonly springBoot = SPRING_BOOT;
  protected readonly storeCode = STORE_CODE;
  protected readonly panelCode = PANEL_CODE;
  protected readonly freshPanelCode = FRESH_PANEL_CODE;
  protected readonly withoutProxyCode = WITHOUT_PROXY_CODE;
  protected readonly visitCounterCode = VISIT_COUNTER_CODE;
  protected readonly leftPageCode = LEFT_PAGE_CODE;
  protected readonly rightPageCode = RIGHT_PAGE_CODE;

  protected readonly scope = signal<Scope>('singleton');
  protected readonly guess = signal<number | null>(null);
  protected readonly result = signal<Result | null>(null);

  protected readonly configCode = computed(() => RUNS[this.scope()].config);
  protected readonly scopeLine = computed(() => SCOPE_LINES[this.scope()]);

  // Three requests, empty until the run fills them.
  protected readonly requests = computed(
    () => this.result()?.run.requests ?? [undefined, undefined, undefined],
  );

  protected choose(scope: Scope): void {
    this.scope.set(scope);
    this.guess.set(null);
    this.result.set(null);
  }

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    const scope = this.scope();
    this.result.set({ guess, run: RUNS[scope], explanation: EXPLANATIONS[scope] });
    this.progress.complete(this.slug());
  }
}

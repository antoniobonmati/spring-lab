import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Method = keyof typeof recording.runs;

const METHODS: readonly SettingOption<Method>[] = [
  { value: 'signedIn', label: 'asks only for a sign-in' },
  { value: 'annotated', label: 'has @PreAuthorize' },
  { value: 'enabled', label: 'has @PreAuthorize, and method security is on' },
];

const EXPLANATIONS: Record<Method, string> = {
  signedIn:
    'The only rule was “signed in”, and Ben is. Nothing compared him with the owner of the note.',
  annotated:
    '@PreAuthorize is only a mark on the method, and nothing reads it until method security is turned on. The application starts and works, and the line protects nothing.',
  enabled:
    'Before running the method, Spring asks your notes whether Ben owns note 1. He does not, so the method does not run. Ana can still edit her own.',
};

@Component({
  selector: 'app-only-the-owner-may-edit',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './only-the-owner-may-edit.html',
  styleUrls: ['../../lesson/lesson.css', './only-the-owner-may-edit.css'],
})
export class OnlyTheOwnerMayEdit {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly recording = recording;
  protected readonly methods = METHODS;
  protected readonly statuses = [200, 403] as const;

  protected readonly method = signal<Method>('signedIn');
  protected readonly guess = signal<number | null>(null);
  /** What the visitor predicted for the run they are looking at. */
  protected readonly predicted = signal<number | null>(null);

  protected readonly explanation = computed(() => EXPLANATIONS[this.method()]);

  /** The note's text at the start, and after each of the two requests. */
  protected readonly timeline = computed(() => {
    const run = this.predicted() === null ? null : recording.runs[this.method()];
    return [
      { request: 'Ana’s note', status: null, text: recording.note },
      ...[
        { name: 'Ben', edit: run?.ben },
        { name: 'Ana', edit: run?.ana },
      ].map(({ name, edit }) => ({
        request: `${name} sends a new text: ${edit?.status ?? '?'}`,
        status: edit?.status ?? null,
        text: edit?.note ?? null,
      })),
    ];
  });

  protected readonly verdict = computed(() => {
    const predicted = this.predicted();
    if (predicted === null) return '';
    const { status } = recording.runs[this.method()].ben;
    return predicted === status
      ? `Right: Ben gets ${status}.`
      : `You said ${predicted}. Ben gets ${status}.`;
  });

  protected choose(method: Method): void {
    this.method.set(method);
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

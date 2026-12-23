import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

const RIGHT = 'Ana’s name too';
const GUESSES = ['Its title and id, as before', RIGHT, 'An error'] as const;
type Guess = (typeof GUESSES)[number];

type Returns = 'entity' | 'view';

const RETURNS: readonly SettingOption<Returns>[] = [
  { value: 'entity', label: 'The Book' },
  { value: 'view', label: 'A BookView' },
];

/** The fields of a recorded JSON object, in the order they arrived. */
const fields = (json: string) =>
  Object.entries(JSON.parse(json) as Record<string, string | number>).map(([name, value]) => ({
    name,
    value,
  }));

@Component({
  selector: 'app-what-does-the-api-show',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './what-does-the-api-show.html',
  styleUrls: ['../../lesson/lesson.css', './what-does-the-api-show.css'],
})
export class WhatDoesTheApiShow {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly guesses = GUESSES;
  protected readonly right = RIGHT;
  protected readonly options = RETURNS;
  protected readonly recording = recording;
  protected readonly yesterday = recording.runs[0].body;

  protected readonly guess = signal<Guess | null>(null);
  /** The guess the run answered; null before the first run. */
  protected readonly answered = signal<Guess | null>(null);
  protected readonly returns = signal<Returns>('entity');

  protected readonly today = computed(() => {
    if (!this.answered()) return null;
    const version = this.returns() === 'view' ? 'view' : 'after';
    return fields(recording.runs.find((run) => run.version === version)!.body);
  });
  protected readonly controller = computed(() =>
    this.returns() === 'view' ? recording.viewController : recording.controller,
  );

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.answered.set(guess);
    this.returns.set('entity');
    this.progress.complete(this.slug());
  }
}

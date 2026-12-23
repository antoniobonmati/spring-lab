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
  { value: 'none', label: 'you do not', note: 'only the setting' },
  { value: 'jsonMapper', label: '@Bean JsonMapper' },
  { value: 'objectMapper', label: '@Bean ObjectMapper' },
  { value: 'customizer', label: '@Bean JsonMapperBuilderCustomizer' },
];

const EXPLANATIONS: Record<Way, string> = {
  none: 'Spring Boot made the only mapper and applied your setting to it. Nothing asked it to leave nulls out.',
  jsonMapper:
    'Your bean wins, and it wins everything: Spring Boot makes no mapper of its own. The naming setting configured that mapper, so it is now read by nobody. Nothing warns you.',
  objectMapper:
    'Your bean does not win. Spring Boot looks for a JsonMapper, and before your method runs all it knows is that it returns an ObjectMapper. So it makes its own too, marks it @Primary, and the web layer writes with that one.',
  customizer:
    'You replaced nothing. Spring Boot built its mapper as before, applied your setting and then handed the builder to you.',
};

// The piece of your code that decides.
const MARKS: Record<Way, string> = {
  none: '',
  jsonMapper: 'JsonMapper mapper()',
  objectMapper: 'ObjectMapper mapper()',
  customizer: 'JsonMapperBuilderCustomizer',
};

const CODE: Record<Way, string> = {
  none: recording.person,
  jsonMapper: recording.jsonMapper,
  objectMapper: recording.objectMapper,
  customizer: recording.customizer,
};

/** A recorded response, in the words of the choices. */
function shape(body: string): string {
  const style = body.includes('first_name') ? 'snake_case' : 'camelCase';
  return `${style}, ${body.includes('null') ? 'null kept' : 'null left out'}`;
}

interface Result {
  readonly guess: string;
  readonly answer: string;
  readonly explanation: string;
}

@Component({
  selector: 'app-your-bean-wins',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './your-bean-wins.html',
  styleUrls: ['../../lesson/lesson.css', './your-bean-wins.css'],
})
export class YourBeanWins {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly choices = [
    'camelCase, null kept',
    'camelCase, null left out',
    'snake_case, null kept',
    'snake_case, null left out',
  ];
  protected readonly ways = WAYS;
  protected readonly springBoot = recording.springBoot;
  protected readonly setting = recording.setting;
  protected readonly controllerCode = recording.controller;
  protected readonly jsonMapperCode = recording.jsonMapper;
  protected readonly customizerCode = recording.customizer;

  protected readonly way = signal<Way>('jsonMapper');
  protected readonly guess = signal<string | null>(null);
  protected readonly result = signal<Result | null>(null);

  protected readonly code = computed(() => CODE[this.way()]);
  protected readonly mark = computed(() => MARKS[this.way()]);
  // What the run showed, or nothing before it.
  protected readonly seen = computed(() => this.result() && recording.runs[this.way()]);

  protected choose(way: Way): void {
    this.way.set(way);
    this.guess.set(null);
    this.result.set(null);
  }

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    const answer = shape(recording.runs[this.way()].body);
    this.result.set({ guess, answer, explanation: EXPLANATIONS[this.way()] });
    this.progress.complete(this.slug());
  }
}

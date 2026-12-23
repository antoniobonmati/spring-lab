import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Release = keyof typeof recording.runs;

const RELEASES: readonly SettingOption<Release>[] = [
  { value: 'renamed', label: 'renames name to title' },
  { value: 'versioned', label: 'keeps both, one for each version' },
  { value: 'defaulted', label: 'does that, and sets a default version' },
];

const OUTCOMES = ['The names', 'Empty names', 'An error'] as const;
type Outcome = (typeof OUTCOMES)[number];

const EXPLANATIONS: Record<Release, string> = {
  renamed:
    'The old app looks for name and finds nothing. The answer is a 200, so nothing on the server says that phones out there now show empty lines.',
  versioned:
    'Once versions are on, every request must say one. The apps already installed were written before there were versions, so they send none, and all of them break.',
  defaulted:
    'A request without a version is taken as version 1, the shape the old app knows. The new app asks for 2 and gets the new one.',
};

interface Call {
  readonly status: number;
  readonly body: string | null;
}

/** The lines an app would show: it reads one field of each product. */
function lines({ body }: Call, field: 'name' | 'title') {
  const products: Record<string, string | number>[] = JSON.parse(body ?? '[]');
  return products.map((product) => ({ text: product[field], price: product['price'] }));
}

function outcomeOf(release: Release): Outcome {
  const call = recording.runs[release].oldApp;
  if (call.status !== 200) return 'An error';
  return lines(call, 'name').every((line) => line.text) ? 'The names' : 'Empty names';
}

@Component({
  selector: 'app-change-it-without-breaking-it',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './change-it-without-breaking-it.html',
  styleUrls: ['../../lesson/lesson.css', './change-it-without-breaking-it.css'],
})
export class ChangeItWithoutBreakingIt {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly recording = recording;
  protected readonly releases = RELEASES;
  protected readonly outcomes = OUTCOMES;

  protected readonly release = signal<Release>('renamed');
  protected readonly guess = signal<Outcome | null>(null);
  /** What the visitor predicted for the run they are looking at. */
  protected readonly predicted = signal<Outcome | null>(null);

  protected readonly properties = computed(() =>
    recording.runs[this.release()].properties.join('\n'),
  );
  protected readonly explanation = computed(() => EXPLANATIONS[this.release()]);

  /** The two apps: what each sends, and what its screen shows after the run. */
  protected readonly phones = computed(() => {
    const run = this.predicted() === null ? null : recording.runs[this.release()];
    return [
      { name: 'Old app', field: 'name' as const, sends: 'no version', call: run?.oldApp },
      { name: 'New app', field: 'title' as const, sends: 'API-Version: 2', call: run?.newApp },
    ].map(({ name, field, sends, call }) => ({
      name,
      sends: `Sends ${sends}, shows ${field}`,
      error: call && call.status !== 200 ? call.status : null,
      lines: call ? lines(call, field) : null,
    }));
  });

  protected readonly verdict = computed(() => {
    const predicted = this.predicted();
    if (!predicted) return '';
    const outcome = outcomeOf(this.release());
    const fact = `the old app shows ${outcome === 'An error' ? 'an error' : outcome.toLowerCase()}`;
    return predicted === outcome
      ? `Right: ${fact}.`
      : `You said “${predicted}”. ${fact.replace('the', 'The')}.`;
  });

  protected choose(release: Release): void {
    this.release.set(release);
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

import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Layout = keyof typeof recording.runs;

const LAYOUTS: readonly SettingOption<Layout>[] = [
  { value: 'layers', label: 'by layer: controller, service, repository' },
  { value: 'open', label: 'by feature: orders, billing' },
  { value: 'closed', label: 'by feature, and only the service of orders is public' },
];

const OUTCOMES = ['60 €', '90 €', 'It does not compile'] as const;
type Outcome = (typeof OUTCOMES)[number];

const EXPLANATIONS: Record<Layout, string> = {
  layers:
    'The repository has to be public, because the service that uses it lives in another package. In Java, public for the service is public for everybody, so billing walks past the rule that leaves cancelled orders out.',
  open: 'The folders tell a better story, and nothing else changed. Java does not care which folder a public class is in: anybody may still import it.',
  closed: `Without the word public, a class is seen only inside its own package, so the shortcut does not compile. Spring still creates and injects those classes. Billing has to ask OrderService, and then the bill is ${recording.rightBill} €.`,
};

const REPOSITORIES: Record<Layout, string> = {
  layers: recording.layeredRepository,
  open: recording.openRepository,
  closed: recording.repository,
};

/** What became of the shortcut: the bill it gave, or no program at all. */
function outcomeOf(layout: Layout): Outcome {
  const { bill } = recording.runs[layout];
  return bill === null ? 'It does not compile' : (`${bill} €` as Outcome);
}

@Component({
  selector: 'app-a-package-for-each-feature',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './a-package-for-each-feature.html',
  styleUrls: ['../../lesson/lesson.css', './a-package-for-each-feature.css'],
})
export class APackageForEachFeature {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly recording = recording;
  protected readonly layouts = LAYOUTS;
  protected readonly outcomes = OUTCOMES;

  protected readonly layout = signal<Layout>('layers');
  protected readonly guess = signal<Outcome | null>(null);
  /** What the visitor predicted for the run they are looking at. */
  protected readonly predicted = signal<Outcome | null>(null);

  protected readonly run = computed(() => recording.runs[this.layout()]);
  protected readonly repository = computed(() => REPOSITORIES[this.layout()]);
  protected readonly explanation = computed(() => EXPLANATIONS[this.layout()]);

  /** The classes of the layout, folder by folder. */
  protected readonly folders = computed(() => {
    const folders = new Map<string, { name: string; isPublic: boolean }[]>();
    for (const { path, isPublic } of this.run().files) {
      const [folder, name] = path.split('/');
      folders.set(folder, [...(folders.get(folder) ?? []), { name, isPublic }]);
    }
    return [...folders].map(([name, classes]) => ({ name, classes }));
  });

  /** The compiler's words, without the long start of the package names. */
  protected readonly error = computed(
    () => this.run().error?.replaceAll('springlab.apackageforeachfeature.closed.', '') ?? null,
  );

  protected readonly verdict = computed(() => {
    const predicted = this.predicted();
    if (!predicted) return '';
    const outcome = outcomeOf(this.layout());
    const fact =
      outcome === 'It does not compile' ? 'it does not compile' : `the bill says ${outcome}`;
    return predicted === outcome
      ? `Right: ${fact}.`
      : `You said “${predicted}”. ${fact[0].toUpperCase()}${fact.slice(1)}.`;
  });

  protected choose(layout: Layout): void {
    this.layout.set(layout);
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

import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Place = keyof typeof recording.runs;

const PLACES: readonly SettingOption<Place>[] = [
  { value: 'service', label: 'a @Transactional service method' },
  { value: 'controller', label: 'the controller' },
  { value: 'noOpenInView', label: 'the controller, with open-in-view off' },
  { value: 'startup', label: 'a task that runs at startup' },
];

const CODE: Record<Place, readonly { readonly code: string; readonly mark: string }[]> = {
  service: [{ code: recording.service, mark: '@Transactional(readOnly = true)' }],
  controller: [{ code: recording.controller, mark: 'order.getLines().size()' }],
  noOpenInView: [
    { code: recording.controller, mark: 'order.getLines().size()' },
    { code: recording.noOpenInView, mark: 'false' },
  ],
  startup: [{ code: recording.startup, mark: 'order.getLines().size()' }],
};

const OUTCOMES = ['3', '0', 'An exception'] as const;
type Outcome = (typeof OUTCOMES)[number];

const EXPLANATIONS: Record<Place, string> = {
  service:
    'The transaction was still open when the list was first used, so Hibernate could run a second query and count three. Loading the order did not load its lines: a one-to-many is lazy.',
  controller:
    'The transaction ended when findById returned, yet the lines still loaded. For a web request, Spring Boot lets Hibernate go on querying after your transactions. That is the setting open-in-view, on unless you turn it off.',
  noOpenInView:
    'Now nothing is left open after findById. The order is there, but its list was never loaded, and asking for its size throws LazyInitializationException. The client gets 500.',
  startup:
    'A startup task is not a web request, so open-in-view does nothing for it. The same line that works in your controller fails here. Read what you need inside a transaction, as the service does.',
};

interface Moment {
  readonly kind: string;
  readonly text: string;
}

/** The moments of a run, in order, grouped by the transaction they happened in. */
interface Part {
  readonly transaction: string | null;
  readonly moments: Moment[];
}

function partsOf(events: readonly Moment[]): readonly Part[] {
  const parts: Part[] = [];
  let open: Part | null = null;
  for (const event of events) {
    if (event.kind === 'begin') {
      open = { transaction: event.text, moments: [] };
      parts.push(open);
    } else if (event.kind === 'commit' || event.kind === 'rollback') {
      open = null;
    } else if (open) {
      open.moments.push(event);
    } else {
      parts.push({ transaction: null, moments: [event] });
    }
  }
  return parts;
}

@Component({
  selector: 'app-one-to-many',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './one-to-many.html',
  styleUrls: ['../../lesson/lesson.css', './one-to-many.css'],
})
export class OneToMany {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly recording = recording;
  protected readonly places = PLACES;
  protected readonly outcomes = OUTCOMES;

  protected readonly place = signal<Place>('service');
  protected readonly guess = signal<Outcome | null>(null);
  /** What the visitor predicted for the run they are looking at. */
  protected readonly predicted = signal<Outcome | null>(null);

  protected readonly code = computed(() => CODE[this.place()]);
  protected readonly explanation = computed(() => EXPLANATIONS[this.place()]);
  protected readonly run = computed(() =>
    this.predicted() === null ? null : recording.runs[this.place()],
  );
  protected readonly parts = computed(() => partsOf(this.run()?.events ?? []));

  protected readonly verdict = computed(() => {
    const run = this.run();
    if (!run) return '';
    const gave = run.result === 'An exception' ? 'an exception' : run.result;
    if (this.predicted() === run.result) return `Right: ${gave}.`;
    const fact = run.result === 'An exception' ? 'It threw an exception' : `It gave ${run.result}`;
    return `You said “${this.predicted()}”. ${fact}.`;
  });

  protected choose(place: Place): void {
    this.place.set(place);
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

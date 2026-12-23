import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Job = keyof typeof recording.runs;
type Fires = keyof (typeof recording.runs)[Job];
type Step = (typeof recording.runs)[Job][Fires]['steps'][number];

const JOBS: readonly SettingOption<Job>[] = [
  { value: 'everyCopy', label: 'just sends the report' },
  { value: 'lock', label: 'takes a database lock, and sends if it got it' },
  { value: 'claim', label: 'writes a row for today, and sends if it was first' },
];

const FIRES: readonly SettingOption<Fires>[] = [
  { value: 'meanwhile', label: 'while copy A is still sending' },
  { value: 'after', label: 'just after copy A has finished' },
];

const NO_PROTECTION =
  '@Scheduled is a timer inside one application. It knows nothing of other copies: each has the timer, and each sends.';
const CLAIMED =
  'The row says today’s run is taken, and it stays when the work is over. Copy B’s insert does nothing, whenever it comes.';

const EXPLANATIONS: Record<Job, Record<Fires, string>> = {
  everyCopy: { meanwhile: NO_PROTECTION, after: NO_PROTECTION },
  lock: {
    meanwhile:
      'Copy B asked while A held the lock, was told no, and did nothing. It looks solved. Now let B fire a moment later.',
    after:
      'A lock guards work while it runs, and says nothing about work already done. When A’s transaction ended the lock was free, so B got it and sent again. Two machines never fire at exactly the same moment.',
  },
  claim: { meanwhile: CLAIMED, after: CLAIMED },
};

const MARKS: Record<Job, string> = {
  everyCopy: '@Scheduled(cron = "${report.cron:0 0 3 * * *}")',
  lock: 'pg_try_advisory_xact_lock(42)',
  claim: 'on conflict do nothing',
};

function words({ copy, does }: Step): string {
  switch (does) {
    case 'fires':
      return 'its timer fires';
    case 'sends':
      return 'sends the report';
    case 'returns':
      return 'the method returns';
    case 'commits':
      return copy === 'A' ? 'commits: the lock is free again' : 'ends its transaction';
    case 'claims today’s run':
      return 'inserts today’s row, if there is none';
    default:
      return does;
  }
}

@Component({
  selector: 'app-it-ran-twice',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './it-ran-twice.html',
  styleUrls: ['../../lesson/lesson.css', './it-ran-twice.css'],
})
export class ItRanTwice {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly recording = recording;
  protected readonly jobs = JOBS;
  protected readonly timings = FIRES;
  protected readonly counts = [1, 2] as const;

  protected readonly job = signal<Job>('lock');
  protected readonly fires = signal<Fires>('after');
  protected readonly guess = signal<number | null>(null);
  /** What the visitor predicted for the run they are looking at. */
  protected readonly predicted = signal<number | null>(null);

  protected readonly code = computed(() => recording[this.job()]);
  protected readonly mark = computed(() => MARKS[this.job()]);
  protected readonly explanation = computed(() => EXPLANATIONS[this.job()][this.fires()]);
  private readonly run = computed(() =>
    this.predicted() === null ? null : recording.runs[this.job()][this.fires()],
  );
  protected readonly steps = computed(() =>
    (this.run()?.steps ?? []).map((step) => ({ copy: step.copy, does: words(step) })),
  );
  protected readonly inbox = computed(() => this.run()?.reports ?? []);

  protected readonly verdict = computed(() => {
    const predicted = this.predicted();
    const run = this.run();
    if (predicted === null || !run) return '';
    const count = run.reports.length;
    const fact = count === 1 ? '1 report is sent' : `${count} reports are sent`;
    return predicted === count ? `Right: ${fact}.` : `You said ${predicted}. In fact ${fact}.`;
  });

  protected chooseJob(job: Job): void {
    this.job.set(job);
    this.forget();
  }

  protected chooseFires(fires: Fires): void {
    this.fires.set(fires);
    this.forget();
  }

  private forget(): void {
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

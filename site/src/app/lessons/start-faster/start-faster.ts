import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Way = keyof typeof recording.ways;

const WAYS: readonly SettingOption<Way>[] = [
  { value: 'aot', label: 'Spring AOT' },
  { value: 'cache', label: 'a JDK AOT cache' },
  { value: 'lazy', label: 'lazy initialization' },
  { value: 'plain', label: 'nothing extra' },
];

const EXPLANATIONS: Record<Way, string> = {
  aot: 'Spring AOT does at build time the work of finding out which beans there are, and writes Java that registers them. The beans themselves are still made at startup, all of them. The price: conditions were decided at the build, so app.reports=true at start changes nothing.',
  cache:
    'The cache is the JDK’s, not Spring’s: classes come already loaded and linked from a file that a training run wrote. Spring does exactly the same work with them and builds the same beans. The price: a training run for every build, and a cache that fits only those jars.',
  lazy: 'Lazy initialization is the only one of these that builds less: no bean is made until something asks for it, and the first request pays for it. The price: a missing mail.host no longer stops the start. The shop says it has started, and the first customer gets a 500.',
  plain:
    'Every singleton is built before the application says it has started. The price is the wait; in return, anything missing stops the start.',
};

/** The shop's beans when app.reports is off. */
const BEANS = recording.ways.plain.atStart;

/** How each way is turned on, as it was run. */
const COMMANDS: Record<Way, string> = {
  aot: recording.ways.aot.options.join('\n'),
  cache: `${recording.training.join(' ')}\n${recording.ways.cache.options.join(' ')}`,
  lazy: recording.ways.lazy.options.join('\n').replace(/^--/, ''),
  plain: '',
};

interface Result {
  readonly guess: number;
  readonly built: number;
  readonly explanation: string;
}

@Component({
  selector: 'app-start-faster',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './start-faster.html',
  styleUrls: ['../../lesson/lesson.css', './start-faster.css'],
})
export class StartFaster {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly choices = [0, 1, 3];
  protected readonly ways = WAYS;
  protected readonly springBoot = recording.springBoot;
  protected readonly mailCode = recording.mail;
  protected readonly reportsCode = recording.reports;
  protected readonly pluginCode = recording.plugin;
  protected readonly buildAppCode = recording.buildApp;
  protected readonly buildMailCode = recording.buildMail;
  protected readonly buildPropertiesCode = recording.buildProperties;

  protected readonly way = signal<Way>('aot');
  protected readonly guess = signal<number | null>(null);
  protected readonly result = signal<Result | null>(null);

  protected readonly command = computed(() => COMMANDS[this.way()]);
  // What the run showed, or nothing before it.
  private readonly seen = computed(() => (this.result() ? recording.ways[this.way()] : null));
  protected readonly beans = computed(() =>
    BEANS.map((name) => ({ name, built: this.seen()?.atStart.includes(name) ?? null })),
  );
  protected readonly facts = computed(() => {
    const seen = this.seen();
    const yes = (value: boolean) => (value ? 'yes' : 'no');
    return [
      { name: 'Beans in the whole context at start', value: seen?.allAtStart },
      {
        name: 'Reads configuration classes at start',
        value: seen && yes(seen.readsConfigurationClasses),
      },
      { name: 'Spring’s classes come from an AOT cache', value: seen && yes(seen.fromCache) },
      {
        name: 'Without mail.host',
        value:
          seen &&
          (seen.startsWithoutMailHost
            ? `starts; GET /orders answers ${seen.ordersWithoutMailHost}`
            : 'does not start'),
      },
      { name: 'With app.reports=true, GET /reports answers', value: seen?.reportsPage },
    ];
  });

  protected choose(way: Way): void {
    this.way.set(way);
    this.guess.set(null);
    this.result.set(null);
  }

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.result.set({
      guess,
      built: recording.ways[this.way()].atStart.length,
      explanation: EXPLANATIONS[this.way()],
    });
    this.progress.complete(this.slug());
  }
}

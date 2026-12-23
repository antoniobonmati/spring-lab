import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Client = keyof typeof recording.runs;

const CLIENTS: readonly SettingOption<Client>[] = [
  { value: 'create', label: 'RestClient.create(url)' },
  { value: 'thread', label: 'the injected builder, on another thread' },
  { value: 'builder', label: 'the injected RestClient.Builder' },
];

const EXPLANATIONS: Record<Client, string> = {
  create:
    'RestClient.create() builds a client Spring Boot knows nothing about. It made no span and sent no traceparent header, so the stock service started a trace of its own. Nothing fails: the two halves are just never joined.',
  thread:
    'The client is the right one, but the current trace lives with the thread. The executor’s thread had none, so the call began a new trace, and the stock service was told of that one.',
  builder:
    'The injected builder comes with observation already set up. The call is a span inside your request’s trace, and it carries that trace to the stock service in the traceparent header.',
};

const MARKS: Record<Client, string> = {
  create: 'RestClient.create(url)',
  thread: 'executor)',
  builder: 'builder.baseUrl(url).build()',
};

interface Result {
  readonly guess: number;
  readonly traces: number;
  readonly explanation: string;
}

@Component({
  selector: 'app-follow-one-request',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './follow-one-request.html',
  styleUrls: ['../../lesson/lesson.css', './follow-one-request.css'],
})
export class FollowOneRequest {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly choices = [1, 2];
  protected readonly clients = CLIENTS;
  protected readonly springBoot = recording.springBoot;
  protected readonly controllerCode = recording.controller;
  protected readonly interfaceCode = recording.interface;
  protected readonly threadCode = recording.thread;
  protected readonly stockCode = recording.stock;
  protected readonly carryCode = recording.carry;

  protected readonly client = signal<Client>('create');
  protected readonly guess = signal<number | null>(null);
  protected readonly result = signal<Result | null>(null);

  protected readonly clientCode = computed(() => recording[this.client()]);
  protected readonly mark = computed(() => MARKS[this.client()]);
  // What the run showed, or nothing before it.
  protected readonly traces = computed(() => {
    const spans = this.result() ? recording.runs[this.client()].spans : [];
    return [...new Set(spans.map((span) => span.trace))].map((name) => ({
      name,
      spans: spans.filter((span) => span.trace === name),
    }));
  });
  protected readonly header = computed(() => {
    if (!this.result()) return '?';
    const header = recording.runs[this.client()].header;
    return header === 'none' ? 'no trace' : header;
  });

  protected choose(client: Client): void {
    this.client.set(client);
    this.guess.set(null);
    this.result.set(null);
  }

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    const spans = recording.runs[this.client()].spans;
    this.result.set({
      guess,
      traces: new Set(spans.map((span) => span.trace)).size,
      explanation: EXPLANATIONS[this.client()],
    });
    this.progress.complete(this.slug());
  }
}

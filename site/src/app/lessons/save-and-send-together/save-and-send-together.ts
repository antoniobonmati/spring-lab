import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DbTable } from '../../lesson/db-table';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Shop = keyof typeof recording.runs;
type Holds = (typeof recording.runs)[Shop]['afterTheCrash'];

const SHOPS: readonly SettingOption<Shop>[] = [
  { value: 'send', label: 'sends after the commit; dies before send()' },
  { value: 'beforeSend', label: 'writes to an outbox; dies before sending' },
  { value: 'beforeMark', label: 'writes to an outbox; dies before marking the row sent' },
];

const EXPLANATIONS: Record<Shop, string> = {
  send: 'The order was committed, and the message existed only in the memory of the process that died. After the restart there is an order and nothing that says the warehouse still has to hear of it.',
  beforeSend:
    'The row in the outbox was written in the same transaction as the order, so it was there after the crash. The relay found it unsent and sent it.',
  beforeMark:
    'The warehouse had the message, but the shop died before it could write that down. After the restart it could not know, so it sent it again. An outbox does not send once: it sends at least once.',
};

function view({ orders, outbox, warehouse }: Holds) {
  return {
    orders: orders.map((order) => ({ cells: [order.id, order.item] })),
    outbox: outbox.map((row) => ({ cells: [row.id, row.item, row.sent ? 'yes' : 'no'] })),
    warehouse: warehouse.length ? warehouse : ['nothing'],
  };
}

interface Result {
  readonly guess: number;
  readonly got: number;
  readonly explanation: string;
}

@Component({
  selector: 'app-save-and-send-together',
  imports: [BuildIt, CodeBehind, CodeSample, DbTable, DeepDive, Experiment, Setting],
  templateUrl: './save-and-send-together.html',
  styleUrls: ['../../lesson/lesson.css', './save-and-send-together.css'],
})
export class SaveAndSendTogether {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly choices = [0, 1, 2];
  protected readonly shops = SHOPS;
  protected readonly springBoot = recording.springBoot;
  protected readonly sendCode = recording.send;
  protected readonly outboxCode = recording.outbox;
  protected readonly relayCode = recording.relay;
  protected readonly warehouseCode = recording.warehouse;
  protected readonly buildAppCode = recording.buildApp;
  protected readonly buildShopCode = recording.buildShop;
  protected readonly buildRelayCode = recording.buildRelay;
  protected readonly buildSchemaCode = recording.buildSchema;
  protected readonly buildPropertiesCode = recording.buildProperties;

  protected readonly shop = signal<Shop>('send');
  protected readonly guess = signal<number | null>(null);
  protected readonly result = signal<Result | null>(null);

  // The two lives of the shop, unknown until they are run.
  protected readonly lives = computed(() => {
    const run = this.result() ? recording.runs[this.shop()] : null;
    return [
      { title: 'When it died', holds: run && view(run.afterTheCrash) },
      { title: 'After the restart', holds: run && view(run.afterTheRestart) },
    ];
  });

  protected choose(shop: Shop): void {
    this.shop.set(shop);
    this.guess.set(null);
    this.result.set(null);
  }

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.result.set({
      guess,
      got: recording.runs[this.shop()].afterTheRestart.warehouse.length,
      explanation: EXPLANATIONS[this.shop()],
    });
    this.progress.complete(this.slug());
  }
}

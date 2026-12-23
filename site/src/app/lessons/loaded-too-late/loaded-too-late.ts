import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Call = keyof typeof recording.runs;
type Place = keyof (typeof recording.runs)[Call];

const CALLS: readonly SettingOption<Call>[] = [
  { value: 'signedIn', label: 'signedIn.equals(owner)' },
  { value: 'owner', label: 'owner.equals(signedIn)' },
];

const PLACES: readonly SettingOption<Place>[] = [
  { value: 'inside', label: 'inside the transaction' },
  { value: 'after', label: 'after it has ended' },
];

const EXPLANATIONS: Record<Call, Record<Place, string>> = {
  signedIn: {
    inside:
      'signedIn is a real Customer. Its argument is a stand-in of another class, so getClass() differs and equals returns false before anything is loaded. No error and no second query, just a wrong answer.',
    after:
      'The same wrong answer. Nothing was called on the stand-in, so nothing needed loading, and nothing told you that the transaction was over.',
  },
  owner: {
    inside:
      'A method called on the stand-in makes it load the real customer, and passes the call to it. There both sides are real Customers, and the emails match.',
    after:
      'Now the call has to load the customer, and the persistence context that could do it is closed. The customer is asked for too late.',
  },
};

// The line that compares, and the line of equals that decides.
const MARKS: Record<Call, Record<Place, string>> = {
  signedIn: {
    inside: 'return signedIn.equals(owner);',
    after: 'return signedIn.equals(orders.ownerOf(orderId));',
  },
  owner: {
    inside: 'return owner.equals(signedIn);',
    after: 'return orders.ownerOf(orderId).equals(signedIn);',
  },
};

const DECIDES: Record<Call, string> = {
  signedIn: 'if (o == null || getClass() != o.getClass()) return false;',
  owner: 'return Objects.equals(email, ((Customer) o).email);',
};

interface Result {
  readonly guess: string;
  readonly gives: string;
  readonly explanation: string;
}

@Component({
  selector: 'app-loaded-too-late',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './loaded-too-late.html',
  styleUrls: ['../../lesson/lesson.css', './loaded-too-late.css'],
})
export class LoadedTooLate {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly choices = ['true', 'false', 'LazyInitializationException'];
  protected readonly calls = CALLS;
  protected readonly places = PLACES;
  protected readonly springBoot = recording.springBoot;
  protected readonly standIn = recording.standIn;
  protected readonly email = recording.email;
  protected readonly customerCode = recording.customer;
  protected readonly orderCode = recording.order;
  protected readonly fixedCustomerCode = recording.fixedCustomer;
  protected readonly fixedOrderCode = recording.fixedOrder;
  protected readonly checkCode = recording.check;
  protected readonly runnerCode = recording.runner;

  protected readonly call = signal<Call>('signedIn');
  protected readonly place = signal<Place>('inside');
  protected readonly guess = signal<string | null>(null);
  protected readonly result = signal<Result | null>(null);

  protected readonly code = computed(() => recording[this.place()]);
  protected readonly mark = computed(() => MARKS[this.call()][this.place()]);
  protected readonly decides = computed(() => DECIDES[this.call()]);
  // What the run showed, or nothing before it.
  protected readonly seen = computed(
    () => this.result() && recording.runs[this.call()][this.place()],
  );
  // A second statement is the stand-in loading the real customer behind it.
  protected readonly loaded = computed(() => (this.seen()?.statements.length ?? 0) > 1);

  protected chooseCall(call: Call): void {
    this.call.set(call);
    this.forget();
  }

  protected choosePlace(place: Place): void {
    this.place.set(place);
    this.forget();
  }

  private forget(): void {
    this.guess.set(null);
    this.result.set(null);
  }

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    const call = this.call();
    const place = this.place();
    this.result.set({
      guess,
      gives: recording.runs[call][place].result,
      explanation: EXPLANATIONS[call][place],
    });
    this.progress.complete(this.slug());
  }
}

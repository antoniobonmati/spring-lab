import { Component, computed, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { RUNS } from '../lessons/how-many-objects/recorded-run';

const WORDS = ['none', 'one', 'two', 'three'];

@Component({
  selector: 'app-opening-question',
  imports: [RouterLink],
  templateUrl: './opening-question.html',
  styleUrl: './opening-question.css',
})
export class OpeningQuestion {
  protected readonly choices = [1, 2, 3];

  // Which CartStore object each class really used, in every one of the three requests.
  protected readonly users = [
    { name: 'CartPanel', instance: RUNS.prototype.requests[0]!.panelStore },
    { name: 'CartHeader', instance: RUNS.prototype.requests[0]!.headerStore },
  ];

  protected readonly answer = signal<number | null>(null);

  protected readonly verdict = computed(() => {
    const answer = this.answer();
    const created = RUNS.prototype.created;
    if (answer === created) return `Right, ${WORDS[created]}.`;
    return `It is ${WORDS[created]}, not ${WORDS[answer ?? 0]}.`;
  });
}

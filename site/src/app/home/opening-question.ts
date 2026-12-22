import { Component, computed, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { RUNS } from '../lessons/how-many-objects/recorded-run';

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
    if (answer === 2) return 'Right, two.';
    return `It is two, not ${answer === 1 ? 'one' : 'three'}.`;
  });
}

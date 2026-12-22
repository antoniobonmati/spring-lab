import { Component, input, model, output } from '@angular/core';

/**
 * Predict, run, understand. Content marked "setup" goes above the question, content marked
 * "stage" is what the visitor watches, and the rest is the answer, shown in a live region.
 */
@Component({
  selector: 'app-experiment',
  template: `
    <section class="ask">
      <ng-content select="[setup]" />
      <fieldset>
        <legend>{{ question() }}</legend>
        <div class="guess">
          @for (option of choices(); track option) {
            <label>
              <input
                type="radio"
                name="prediction"
                [value]="option"
                [checked]="choice() === option"
                (change)="choice.set(option)"
              />
              <span>{{ option }}</span>
            </label>
          }
        </div>
      </fieldset>
      <div class="go">
        <button
          type="button"
          class="btn run"
          aria-describedby="run-hint"
          [disabled]="choice() === null"
          (click)="run.emit()"
        >
          Run it
        </button>
        <p id="run-hint">
          @if (choice() === null) {
            Pick an answer first.
          }
        </p>
      </div>
    </section>
    <div class="stage">
      <div class="pin"><ng-content select="[stage]" /></div>
    </div>
    <div class="why" aria-live="polite"><ng-content /></div>
  `,
  styleUrl: './experiment.css',
})
export class Experiment<T extends string | number> {
  readonly question = input.required<string>();
  readonly choices = input.required<readonly T[]>();
  readonly choice = model<T | null>(null);
  readonly run = output();
}

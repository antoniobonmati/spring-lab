import { Component } from '@angular/core';

/**
 * "The code behind it": the lesson's code samples, side by side where there is room. Paragraphs
 * marked "intro" stand above them.
 */
@Component({
  selector: 'app-code-behind',
  template: `
    <section aria-labelledby="code-title">
      <h2 id="code-title">The code behind it</h2>
      <div class="intro"><ng-content select="[intro]" /></div>
      <div class="samples"><ng-content /></div>
    </section>
  `,
  styles: `
    :host {
      display: block;
      grid-column: 1 / -1;
      margin-top: 36px;
    }

    h2 {
      margin-bottom: 12px;
      font-size: 1.35rem;
    }

    .intro {
      display: grid;
      gap: 12px;
      max-width: 42rem;
    }

    .intro:not(:empty) {
      margin-bottom: 12px;
    }

    .samples {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(min(100%, 520px), 1fr));
      align-items: start;
      gap: 16px;
    }
  `,
})
export class CodeBehind {}

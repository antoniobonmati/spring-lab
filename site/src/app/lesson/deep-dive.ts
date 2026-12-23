import { Component, ViewEncapsulation } from '@angular/core';

/** "In depth": each projected section has an h3, in two columns that read top to bottom. */
@Component({
  selector: 'app-deep-dive',
  template: `
    <h2 id="depth-title">In depth</h2>
    <div class="columns"><ng-content /></div>
  `,
  host: { role: 'region', 'aria-labelledby': 'depth-title' },
  // The sections belong to the lesson, so the rules start at this element instead.
  encapsulation: ViewEncapsulation.None,
  styles: `
    app-deep-dive {
      display: block;
      grid-column: 1 / -1;
      margin-top: 48px;
    }

    app-deep-dive h2 {
      font-size: 1.7rem;
    }

    app-deep-dive .columns {
      columns: 2;
      column-gap: clamp(28px, 4vw, 64px);
      margin-top: 12px;
    }

    app-deep-dive section {
      display: grid;
      grid-template-columns: minmax(0, 1fr);
      gap: 12px;
      padding-bottom: 28px;
      break-inside: avoid;
    }

    app-deep-dive h3 {
      font-size: 1.2rem;
      line-height: 1.3;
    }

    @media (max-width: 860px) {
      app-deep-dive .columns {
        columns: 1;
      }
    }
  `,
})
export class DeepDive {}

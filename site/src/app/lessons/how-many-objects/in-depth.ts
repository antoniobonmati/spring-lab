import { Component } from '@angular/core';
import { CodeSample } from '../../lesson/code-sample';
import { FRESH_PANEL_CODE, WITHOUT_PROXY_CODE } from './recorded-run';

@Component({
  selector: 'app-in-depth',
  imports: [CodeSample],
  templateUrl: './in-depth.html',
  styles: `
    :host {
      display: block;
      grid-column: 1 / -1;
      margin-top: 48px;
    }

    /* Two columns read top to bottom; one on phones. */
    div {
      columns: 2;
      column-gap: clamp(28px, 4vw, 64px);
      margin-top: 12px;
    }

    section {
      display: grid;
      gap: 12px;
      padding-bottom: 28px;
      break-inside: avoid;
    }

    h2 {
      font-size: 1.7rem;
    }

    h3 {
      font-size: 1.2rem;
      line-height: 1.3;
    }

    @media (max-width: 860px) {
      div {
        columns: 1;
      }
    }
  `,
})
export class InDepth {
  protected readonly freshPanelCode = FRESH_PANEL_CODE;
  protected readonly withoutProxyCode = WITHOUT_PROXY_CODE;
}

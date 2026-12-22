import { Component } from '@angular/core';

/**
 * The end of a lesson: a task the visitor builds in their own project and editor, how to know
 * it works, and a solution to compare with. The solution sits in a native details element, so
 * it opens and closes without JavaScript. It holds no state and never touches Progress.
 */
@Component({
  selector: 'app-build-it',
  template: `
    <section>
      <h2>Now build it</h2>
      <div class="task"><ng-content select="[task]" /></div>
      <p class="done"><b>You are done when:</b>&ngsp;<ng-content select="[done-when]" /></p>
      <details>
        <summary>Show a solution</summary>
        <div class="solution"><ng-content select="[solution]" /></div>
      </details>
    </section>
  `,
  styles: `
    :host {
      display: block;
      grid-column: 1 / -1;
      margin-top: 48px;
    }

    h2 {
      font-size: 1.7rem;
    }

    .task,
    .done {
      max-width: 42rem;
      margin-top: 12px;
    }

    .done {
      padding: 12px 18px;
      border-radius: 12px;
      background: var(--paper);
    }

    details {
      margin-top: 16px;
    }

    .solution {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(min(100%, 500px), 1fr));
      align-items: start;
      gap: 16px;
      margin-top: 16px;
    }

    /* Replaces the native marker; it points down once open. */
    summary {
      display: inline-flex;
      align-items: center;
      gap: 10px;
      min-height: 44px;
      padding: 9px 22px;
      border-radius: 10px;
      background: var(--paper);
      font-weight: 600;
      cursor: pointer;
      list-style: none;
    }

    summary::-webkit-details-marker {
      display: none;
    }

    summary::before {
      content: '';
      width: 0;
      height: 0;
      border-block: 5px solid transparent;
      border-left: 8px solid var(--one);
      transition: rotate 0.15s var(--ease);
    }

    details[open] summary::before {
      rotate: 90deg;
    }
  `,
})
export class BuildIt {}

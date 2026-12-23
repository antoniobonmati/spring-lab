import { Component, computed, input } from '@angular/core';

/** One test method of a recorded run; "failure" is empty when it passed. */
export interface TestResult {
  readonly test: string;
  readonly failure: string;
}

/** What running the visitor's tests says: each test, and the count Maven prints. */
@Component({
  selector: 'app-test-run',
  template: `
    <p class="command"><code>./mvnw test</code></p>
    <ul>
      @for (result of results(); track result.test) {
        <li [attr.data-result]="ran() ? (result.failure ? 'failed' : 'passed') : null">
          <code>{{ result.test }}</code>
          {{ ' ' }}
          <b>{{ ran() ? (result.failure ? 'failed' : 'passed') : '?' }}</b>
          @if (ran() && result.failure) {
            {{ ' ' }}
            <span>{{ result.failure }}</span>
          }
        </li>
      }
    </ul>
    <p class="summary">
      <output>{{ summary() }}</output>
    </p>
  `,
  styles: `
    :host {
      display: block;
      padding: 12px 14px;
      border: 2px solid var(--control);
      border-radius: 14px;
    }

    .command {
      margin-bottom: 8px;
      color: var(--soft);
      font-weight: 700;
    }

    ul {
      display: grid;
      gap: 8px;
    }

    li {
      display: flex;
      flex-wrap: wrap;
      justify-content: space-between;
      gap: 4px 12px;
      padding: 8px 12px;
      border: 2px solid var(--line);
      border-radius: 8px;
      overflow-wrap: anywhere;
    }

    /* The word says passed or failed; the colour only draws the eye. */
    li[data-result='passed'] {
      border-color: var(--three);
    }

    li[data-result='failed'] {
      border-color: var(--two);
      animation: rise 0.45s var(--ease);
    }

    span {
      flex-basis: 100%;
      padding: 8px 10px;
      border-radius: 8px;
      background: var(--fog);
      font:
        0.85rem/1.6 ui-monospace,
        'SF Mono',
        Menlo,
        Consolas,
        monospace;
      white-space: pre-wrap;
    }

    .summary {
      margin-top: 10px;
      font-weight: 700;
      text-align: center;
    }
  `,
})
export class TestRun {
  readonly results = input.required<readonly TestResult[]>();
  /** False while the visitor has not run them: only the names are known. */
  readonly ran = input.required<boolean>();

  protected readonly summary = computed(() => {
    if (!this.ran()) return '?';
    const failures = this.results().filter(({ failure }) => failure).length;
    return `Tests run: ${this.results().length}, Failures: ${failures}`;
  });
}

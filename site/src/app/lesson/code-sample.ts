import { Component, computed, input } from '@angular/core';

/** A block of code, with one piece of it marked. */
@Component({
  selector: 'app-code-sample',
  // Focusable, so a keyboard can scroll a long line.
  template: `<pre
    tabindex="0"
  ><code>{{ parts().before }}@if (parts().marked) {<mark>{{ parts().marked }}</mark>}{{ parts().after }}</code></pre>`,
  styles: `
    :host {
      display: block;
      min-width: 0;
    }

    pre {
      margin: 0;
      padding: 16px 18px;
      overflow-x: auto;
      border-radius: 14px;
      background: var(--code);
      color: var(--code-ink);
      font:
        14px/1.65 ui-monospace,
        'SF Mono',
        Menlo,
        Consolas,
        monospace;
    }

    mark {
      padding: 1px 4px;
      border-radius: 4px;
      background: var(--mark);
      color: var(--code);
    }
  `,
})
export class CodeSample {
  readonly code = input.required<string>();
  /** A piece of the code to mark. Nothing is marked if the code does not contain it. */
  readonly mark = input('');

  protected readonly parts = computed(() => {
    const code = this.code();
    const mark = this.mark();
    const start = mark ? code.indexOf(mark) : -1;
    return start < 0
      ? { before: code, marked: '', after: '' }
      : { before: code.slice(0, start), marked: mark, after: code.slice(start + mark.length) };
  });
}

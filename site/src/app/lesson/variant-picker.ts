import { Component, input, output } from '@angular/core';

export interface Variant<T extends string> {
  readonly value: T;
  readonly label: string;
}

/** Chooses which version of the code a lesson's run uses. One on each page. */
@Component({
  selector: 'app-variant-picker',
  template: `
    <fieldset>
      <legend>{{ legend() }}</legend>
      @for (variant of variants(); track variant.value) {
        <label>
          <input
            type="radio"
            name="variant"
            [value]="variant.value"
            [checked]="selected() === variant.value"
            (change)="picked.emit(variant.value)"
          />
          {{ variant.label }}
        </label>
      }
    </fieldset>
  `,
  styles: `
    :host {
      display: block;
      margin-top: 20px;
    }

    fieldset {
      margin: 0;
      padding: 0;
      border: 0;
    }

    legend {
      margin-bottom: 8px;
      padding: 0;
      font-weight: 700;
    }

    label {
      display: flex;
      align-items: center;
      gap: 12px;
      min-height: 44px;
      line-height: 1.35;
      cursor: pointer;
    }

    input {
      flex: none;
      width: 22px;
      height: 22px;
      margin: 0;
      border: 2px solid var(--control);
      border-radius: 50%;
      appearance: none;
      background: var(--paper);
      cursor: pointer;
    }

    input:checked {
      border: 7px solid var(--ink);
    }
  `,
})
export class VariantPicker<T extends string> {
  readonly legend = input.required<string>();
  readonly variants = input.required<readonly Variant<T>[]>();
  readonly selected = input.required<T>();
  readonly picked = output<T>();
}

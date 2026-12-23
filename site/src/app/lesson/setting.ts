import { Component, input, model } from '@angular/core';

export interface SettingOption<T extends string> {
  readonly value: T;
  readonly label: string;
  /** A few words after the label, such as "the default". */
  readonly note?: string;
}

/** One thing the visitor changes before a run. */
@Component({
  selector: 'app-setting',
  template: `
    <fieldset>
      <legend>{{ legend() }}</legend>
      @for (option of options(); track option.value) {
        <label>
          <input
            type="radio"
            [name]="name()"
            [value]="option.value"
            [checked]="value() === option.value"
            (change)="value.set(option.value)"
          />
          <span
            >{{ option.label }}
            @if (option.note) {
              <small>{{ option.note }}</small>
            }
          </span>
        </label>
      }
    </fieldset>
  `,
  styles: `
    :host {
      display: block;
      margin-top: 24px;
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

    span {
      min-width: 0;
      overflow-wrap: anywhere;
    }

    small {
      margin-left: 6px;
      color: var(--soft);
    }
  `,
})
export class Setting<T extends string> {
  readonly legend = input.required<string>();
  /** The radio group's name, unique in the lesson. */
  readonly name = input.required<string>();
  readonly options = input.required<readonly SettingOption<T>[]>();
  readonly value = model.required<T>();
}

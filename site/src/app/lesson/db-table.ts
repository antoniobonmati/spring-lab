import { Component, input } from '@angular/core';

export interface DbRow {
  readonly cells: readonly (string | number)[];
  /** A word that says what happened to this row, such as "new". */
  readonly note?: string;
}

/** A table of a database, as it is at one moment. */
@Component({
  selector: 'app-db-table',
  template: `
    <table>
      <caption>
        table
        <code>{{ name() }}</code>
      </caption>
      <thead>
        <tr>
          @for (column of columns(); track column) {
            <th scope="col">{{ column }}</th>
            {{ ' ' }}
          }
        </tr>
      </thead>
      <tbody>
        @for (row of rows(); track $index) {
          <tr [class.noted]="row.note">
            @for (cell of row.cells; track $index; let last = $last) {
              <td>
                {{ cell }}
                @if (last && row.note) {
                  <small>{{ row.note }}</small>
                }
              </td>
              {{ ' ' }}
            }
          </tr>
        } @empty {
          <tr>
            <td class="nothing" [attr.colspan]="columns().length">
              {{ rows() ? 'no rows' : '?' }}
            </td>
          </tr>
        }
      </tbody>
    </table>
  `,
  styles: `
    :host {
      display: block;
    }

    table {
      width: 100%;
      border-collapse: collapse;
      table-layout: fixed;
    }

    caption {
      margin-bottom: 4px;
      color: var(--soft);
      font-size: 0.85rem;
      font-weight: 700;
      text-align: left;
    }

    th,
    td {
      padding: 6px 12px;
      border: 2px solid var(--line);
      text-align: left;
      vertical-align: top;
      overflow-wrap: anywhere;
    }

    th {
      font-size: 0.85rem;
    }

    /* The id column only holds a number. */
    th:first-child:not(:last-child) {
      width: 4.5rem;
    }

    td {
      font-variant-numeric: tabular-nums;
    }

    .nothing {
      border-style: dashed;
      color: var(--soft);
      text-align: center;
    }

    /* The word says what happened; the colour only draws the eye. */
    .noted td {
      background: var(--fog);
      animation: rise 0.45s var(--ease);
    }

    small {
      margin-left: 8px;
      color: var(--two);
      font-weight: 700;
    }
  `,
})
export class DbTable {
  readonly name = input.required<string>();
  readonly columns = input.required<readonly string[]>();
  /** Null while what the table holds is not known. */
  readonly rows = input.required<readonly DbRow[] | null>();
}

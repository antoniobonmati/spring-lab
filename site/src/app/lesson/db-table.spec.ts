import { Component, signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { DbRow, DbTable } from './db-table';

@Component({
  imports: [DbTable],
  template: `<app-db-table name="book" [columns]="['id', 'title']" [rows]="rows()" />`,
})
class TestHost {
  readonly rows = signal<readonly DbRow[] | null>(null);
}

describe('DbTable', () => {
  it('shows the rows of a table, none, or that they are not known yet', async () => {
    const fixture = TestBed.createComponent(TestHost);
    await fixture.whenStable();
    const host: HTMLElement = fixture.nativeElement;
    const clean = (element: Element) => element.textContent?.replace(/\s+/g, ' ').trim();
    const rows = () => [...host.querySelectorAll('tbody tr')].map(clean);

    expect(clean(host.querySelector('caption')!)).toBe('table book');
    expect([...host.querySelectorAll('th')].map(clean)).toEqual(['id', 'title']);
    expect(rows()).toEqual(['?']);

    fixture.componentInstance.rows.set([]);
    await fixture.whenStable();
    expect(rows()).toEqual(['no rows']);

    fixture.componentInstance.rows.set([
      { cells: [1, 'Emma'] },
      { cells: [2, 'Dune'], note: 'new' },
    ]);
    await fixture.whenStable();
    // A marked row says why in words, not only with colour.
    expect(rows()).toEqual(['1 Emma', '2 Dune new']);
  });
});

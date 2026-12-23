import { Component, signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { TestResult, TestRun } from './test-run';

@Component({
  imports: [TestRun],
  template: `<app-test-run [results]="results()" [ran]="ran()" />`,
})
class TestHost {
  readonly results = signal<readonly TestResult[]>([
    { test: 'findsEmma', failure: '' },
    { test: 'findsDune', failure: 'expected: 1\n but was: 0' },
  ]);
  readonly ran = signal(false);
}

describe('TestRun', () => {
  it('names the tests, and after the run says which passed and why one did not', async () => {
    const fixture = TestBed.createComponent(TestHost);
    await fixture.whenStable();
    const host: HTMLElement = fixture.nativeElement;
    const clean = (element: Element | null) => element?.textContent?.replace(/\s+/g, ' ').trim();
    const tests = () => [...host.querySelectorAll('li')].map(clean);

    expect(tests()).toEqual(['findsEmma ?', 'findsDune ?']);
    expect(clean(host.querySelector('output'))).toBe('?');

    fixture.componentInstance.ran.set(true);
    await fixture.whenStable();
    expect(tests()).toEqual(['findsEmma passed', 'findsDune failed expected: 1 but was: 0']);
    expect(clean(host.querySelector('output'))).toBe('Tests run: 2, Failures: 1');
  });
});

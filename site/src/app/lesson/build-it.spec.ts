import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { BuildIt } from './build-it';

@Component({
  imports: [BuildIt],
  template: `
    <app-build-it>
      <p task>Build a counter in your own project.</p>
      <ng-container done-when>Both pages count together.</ng-container>
      <div solution><p>@Scope("prototype")</p></div>
    </app-build-it>
  `,
})
class TestHost {}

describe('BuildIt', () => {
  it('shows the task, when you are done, and a solution closed at first', async () => {
    const fixture = TestBed.createComponent(TestHost);
    await fixture.whenStable();
    const host: HTMLElement = fixture.nativeElement;

    expect(host.querySelector('h2')?.textContent).toBe('Now build it');
    expect(host.textContent).toContain('Build a counter in your own project.');
    expect(host.textContent).toContain('You are done when: Both pages count together.');

    // A native details element: closed at first, and it opens without JavaScript.
    const details = host.querySelector('details');
    expect(details).not.toBeNull();
    expect(details?.hasAttribute('open')).toBe(false);
    expect(details?.querySelector('summary')?.textContent).toContain('solution');
    expect(details?.textContent).toContain('@Scope("prototype")');
  });
});

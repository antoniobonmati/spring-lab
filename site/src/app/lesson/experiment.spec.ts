import { Component, signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Experiment } from './experiment';

@Component({
  imports: [Experiment],
  template: `<app-experiment question="What happens?" [choices]="choices" [(choice)]="choice" />`,
})
class TestHost {
  readonly choices = ['201 Created', 'it does not start'];
  readonly choice = signal<string | null>(null);
}

describe('Experiment', () => {
  it('takes text choices, and asks for an answer before it runs', async () => {
    const fixture = TestBed.createComponent(TestHost);
    await fixture.whenStable();
    const host: HTMLElement = fixture.nativeElement;
    const run = () => host.querySelector<HTMLButtonElement>('.run');
    const hint = () => host.querySelector('#run-hint')?.textContent?.trim();

    expect([...host.querySelectorAll('label')].map((label) => label.textContent?.trim())).toEqual([
      '201 Created',
      'it does not start',
    ]);
    expect(run()?.disabled).toBe(true);
    expect(hint()).toBe('Pick an answer first.');

    host.querySelector<HTMLInputElement>('input[value="it does not start"]')?.click();
    await fixture.whenStable();

    expect(fixture.componentInstance.choice()).toBe('it does not start');
    expect(run()?.disabled).toBe(false);
    expect(hint()).toBe('');
  });
});

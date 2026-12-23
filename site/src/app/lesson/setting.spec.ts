import { Component, signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Setting, SettingOption } from './setting';

@Component({
  imports: [Setting],
  template: `<app-setting legend="Scope" name="scope" [options]="options" [(value)]="value" />`,
})
class TestHost {
  readonly options: readonly SettingOption<string>[] = [
    { value: 'singleton', label: 'singleton', note: 'the default' },
    { value: 'prototype', label: 'prototype' },
  ];
  readonly value = signal('singleton');
}

describe('Setting', () => {
  it('is a named group of radios that follows its value and sets it', async () => {
    const fixture = TestBed.createComponent(TestHost);
    await fixture.whenStable();
    const host: HTMLElement = fixture.nativeElement;
    const radios = () => [...host.querySelectorAll<HTMLInputElement>('input[type="radio"]')];
    const checked = () => radios().map((radio) => radio.checked);
    const labels = [...host.querySelectorAll('label')].map((label) =>
      label.textContent?.replace(/\s+/g, ' ').trim(),
    );

    expect(host.querySelector('legend')?.textContent).toBe('Scope');
    expect(labels).toEqual(['singleton the default', 'prototype']);
    expect(radios().map((radio) => radio.name)).toEqual(['scope', 'scope']);
    expect(checked()).toEqual([true, false]);

    radios()[1].click();
    await fixture.whenStable();
    expect(fixture.componentInstance.value()).toBe('prototype');

    fixture.componentInstance.value.set('singleton');
    await fixture.whenStable();
    expect(checked()).toEqual([true, false]);
  });
});

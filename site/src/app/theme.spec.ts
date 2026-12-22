import { DOCUMENT } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Theme } from './theme';

function device(dark: boolean) {
  const listeners: ((event: { matches: boolean }) => void)[] = [];
  Object.defineProperty(TestBed.inject(DOCUMENT).defaultView, 'matchMedia', {
    configurable: true,
    value: () => ({
      matches: dark,
      addEventListener: (_: string, listener: (typeof listeners)[number]) =>
        listeners.push(listener),
    }),
  });
  return { change: (matches: boolean) => listeners.forEach((listener) => listener({ matches })) };
}

const applied = () => document.documentElement.dataset['theme'];

describe('Theme', () => {
  afterEach(() => {
    vi.restoreAllMocks();
    localStorage.clear();
    delete document.documentElement.dataset['theme'];
  });

  it('follows the device until the visitor chooses', () => {
    const system = device(true);
    const theme = TestBed.inject(Theme);
    expect(theme.dark()).toBe(true);
    system.change(false);
    expect(theme.dark()).toBe(false);
    expect(applied()).toBeUndefined();
    expect(localStorage.getItem('theme')).toBeNull();

    theme.toggle();
    system.change(false);
    expect(theme.dark()).toBe(true);
  });

  it('starts from the saved choice and saves a new one', () => {
    localStorage.setItem('theme', 'dark');
    device(false);
    const theme = TestBed.inject(Theme);
    expect(theme.dark()).toBe(true);

    theme.toggle();
    expect(theme.dark()).toBe(false);
    expect(applied()).toBe('light');
    expect(localStorage.getItem('theme')).toBe('light');
  });

  it('still works when storage throws', () => {
    const denied = () => {
      throw new DOMException('denied', 'SecurityError');
    };
    const read = vi.spyOn(Storage.prototype, 'getItem').mockImplementation(denied);
    const write = vi.spyOn(Storage.prototype, 'setItem').mockImplementation(denied);
    device(true);
    const theme = TestBed.inject(Theme);
    expect(theme.dark()).toBe(true);

    theme.toggle();
    expect(theme.dark()).toBe(false);
    expect(applied()).toBe('light');
    expect(read).toHaveBeenCalled();
    expect(write).toHaveBeenCalled();
  });
});

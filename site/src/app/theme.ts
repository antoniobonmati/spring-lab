import { computed, DOCUMENT, inject, Service, signal } from '@angular/core';

type ThemeName = 'light' | 'dark';

// src/index.html reads the same key before first paint.
const KEY = 'theme';

/** Follows the device until the visitor chooses, then remembers the choice. */
@Service()
export class Theme {
  private readonly document = inject(DOCUMENT);
  // There is no matchMedia (or storage) while the page is prerendered.
  private readonly device = this.document.defaultView?.matchMedia?.('(prefers-color-scheme: dark)');

  private readonly deviceDark = signal(this.device?.matches ?? false);
  private readonly choice = signal(this.saved());

  readonly dark = computed(() => {
    const choice = this.choice();
    return choice ? choice === 'dark' : this.deviceDark();
  });

  constructor() {
    this.device?.addEventListener('change', (event) => this.deviceDark.set(event.matches));
  }

  toggle(): void {
    const next: ThemeName = this.dark() ? 'light' : 'dark';
    this.choice.set(next);
    this.document.documentElement.dataset['theme'] = next;
    try {
      this.document.defaultView?.localStorage.setItem(KEY, next);
    } catch {
      // Storage is blocked: the choice lasts for this visit only.
    }
  }

  private saved(): ThemeName | null {
    try {
      const value = this.document.defaultView?.localStorage.getItem(KEY);
      return value === 'light' || value === 'dark' ? value : null;
    } catch {
      return null;
    }
  }
}

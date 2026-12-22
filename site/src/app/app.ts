import { afterNextRender, Component, DOCUMENT, inject, Injector } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router, RouterLink, RouterOutlet } from '@angular/router';
import { filter } from 'rxjs';
import { Theme } from './theme';

@Component({
  selector: 'app-root',
  imports: [RouterLink, RouterOutlet],
  templateUrl: './app.html',
})
export class App {
  protected readonly theme = inject(Theme);

  constructor() {
    const document = inject(DOCUMENT);
    const injector = inject(Injector);
    inject(Router)
      .events.pipe(
        // Navigation 1 opens the site: focus stays where the browser put it.
        filter((event) => event instanceof NavigationEnd && event.id > 1),
        takeUntilDestroyed(),
      )
      .subscribe(() => {
        afterNextRender(() => document.querySelector('h1')?.focus(), { injector });
      });
  }

  protected skipToContent(event: Event, main: HTMLElement): void {
    // With <base href="/">, following "#main" would navigate to the home page.
    event.preventDefault();
    main.focus();
  }
}

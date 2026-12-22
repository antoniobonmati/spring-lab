import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-not-found-page',
  imports: [RouterLink],
  template: `
    <h1 tabindex="-1">Page not found</h1>
    <p>There is nothing at this address.</p>
    <a routerLink="/">Go to the home page</a>
  `,
  styles: `
    :host {
      display: grid;
      gap: 16px;
      justify-items: start;
      max-width: 42rem;
      margin: auto;
      padding: clamp(32px, 8vw, 96px) 16px;
    }
  `,
})
export class NotFoundPage {}

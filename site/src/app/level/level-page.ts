import { Component, computed, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { findLevel, LEVELS } from '../curriculum';
import { TopicTree } from './topic-tree';

@Component({
  selector: 'app-level-page',
  imports: [RouterLink, TopicTree],
  template: `
    @if (current(); as current) {
      <header>
        <p><a routerLink="/">All levels</a>, level {{ number() }} of {{ total }}</p>
        <h1 tabindex="-1">{{ current.title }}</h1>
        <p class="summary">{{ current.summary }}</p>
      </header>
      <app-topic-tree [groups]="current.groups" [finalProject]="current.finalProject" />
    }
  `,
  styles: `
    :host {
      display: block;
      max-width: 1440px;
      margin: auto;
      padding: 12px clamp(16px, 4vw, 56px) 72px;
    }

    header {
      max-width: 42rem;
      margin: 0 auto 26px;
      color: var(--soft);
      text-align: center;
    }

    h1 {
      margin: 6px 0 14px;
      color: var(--ink);
      font-size: clamp(2.1rem, 4.4vw, 3.4rem);
      line-height: 1.08;
      letter-spacing: -0.025em;
      text-wrap: balance;
    }

    .summary {
      font-size: 1.1rem;
      text-wrap: balance;
    }

    @media (max-width: 860px) {
      header {
        margin-inline: 0;
        text-align: left;
      }
    }
  `,
})
export class LevelPage {
  // The router fills this from the address.
  readonly level = input.required<string>();

  protected readonly total = LEVELS.length;
  protected readonly current = computed(() => findLevel(this.level()));
  protected readonly number = computed(
    () => LEVELS.findIndex((level) => level.slug === this.level()) + 1,
  );
}

import { Component, computed, inject, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Topic } from '../curriculum';
import { Progress } from '../progress';
import { countDone, openingLesson } from '../syllabus-progress';

@Component({
  selector: 'app-topic-leaf',
  imports: [RouterLink],
  // The one topic you can open is the starting point.
  host: { '[class.start]': 'opens()' },
  template: `
    <strong>
      @if (opens(); as lesson) {
        <a [routerLink]="['/learn', topic().slug, lesson.slug]">{{ topic().title }}</a>
      } @else {
        {{ topic().title }}
      }
    </strong>
    <span>{{ topic().question }}</span>
    <em>
      @if (opens()) {
        {{ done() }} of {{ topic().lessons.length }} lessons done
      } @else {
        Coming soon
      }
    </em>
  `,
  styles: `
    :host {
      position: relative;
      display: block;
      padding: 17px 20px;
      border-radius: 14px;
      background: var(--paper);
    }

    :host(.start) {
      --soft: color-mix(in srgb, var(--paper) 82%, var(--ink));
      background: var(--ink);
      color: var(--paper);
      transition: transform 0.2s var(--ease);
    }

    :host(.start:hover) {
      transform: translateY(-2px);
    }

    :host(:has(:focus-visible)) {
      outline: 3px solid var(--one);
      outline-offset: 3px;
    }

    /* The whole card opens the topic. */
    a::after {
      content: '';
      position: absolute;
      inset: 0;
    }

    a {
      text-decoration: none;
    }

    a:focus-visible {
      outline: none;
    }

    strong,
    span,
    em {
      display: block;
    }

    strong {
      font-size: 1.16rem;
      line-height: 1.3;
    }

    span {
      color: var(--soft);
    }

    em {
      margin-top: 6px;
      color: var(--soft);
      font-size: 0.85rem;
      font-style: normal;
      font-weight: 600;
    }
  `,
})
export class TopicLeaf {
  private readonly progress = inject(Progress);

  readonly topic = input.required<Topic>();

  protected readonly opens = computed(() => openingLesson(this.topic(), this.progress.isDone));
  protected readonly done = computed(() => countDone(this.topic().lessons, this.progress.isDone));
}

import { Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { LEVELS } from '../curriculum';
import { Progress } from '../progress';
import { syllabusProgress } from '../syllabus-progress';

/** How far the visitor is, and where to go on. Nothing until a first lesson is done. */
@Component({
  selector: 'app-your-progress',
  imports: [RouterLink],
  template: `
    @if (progress().done) {
      <section aria-labelledby="your-progress-title">
        <div>
          <h2 id="your-progress-title">Your progress</h2>
          <p>{{ progress().done }} of {{ progress().total }} lessons done</p>
        </div>
        @if (progress().next; as next) {
          <a class="btn" [routerLink]="['/learn', next.topic.slug, next.lesson.slug]"
            >Continue: {{ next.lesson.title }}</a
          >
        } @else {
          <p>You have done every lesson written so far.</p>
        }
      </section>
    }
  `,
  styles: `
    :host {
      display: block;
    }

    section {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      justify-content: space-between;
      gap: 12px 24px;
      margin-bottom: 16px;
      padding: 18px 24px;
      border-radius: 14px;
      background: var(--paper);
    }

    h2 {
      font-size: 1.35rem;
      line-height: 1.3;
    }

    p {
      color: var(--soft);
    }

    a {
      max-width: 100%;
    }
  `,
})
export class YourProgress {
  private readonly visitor = inject(Progress);

  protected readonly progress = computed(() => syllabusProgress(LEVELS, this.visitor.isDone));
}

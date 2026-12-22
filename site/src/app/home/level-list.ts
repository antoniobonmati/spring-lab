import { Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { LEVELS } from '../curriculum';
import { Progress } from '../progress';

@Component({
  selector: 'app-level-list',
  imports: [RouterLink],
  host: { role: 'region', 'aria-label': 'Levels' },
  template: `
    <ol>
      @for (level of levels(); track level.slug) {
        <li>
          <b aria-hidden="true">{{ $index + 1 }}</b>
          <h3>
            <a [routerLink]="['/learn', level.slug]">{{ level.title }}</a>
          </h3>
          <p>{{ level.summary }}</p>
          <small>
            @if (level.started) {
              {{ level.done }} of {{ level.total }} lessons done
            } @else {
              {{ level.total }} lessons, coming soon
            }
          </small>
        </li>
      }
    </ol>
  `,
  styleUrl: './level-list.css',
})
export class LevelList {
  private readonly progress = inject(Progress);

  protected readonly levels = computed(() =>
    LEVELS.map(({ slug, title, summary, groups }) => {
      const lessons = groups.flatMap((group) => group.topics).flatMap((topic) => topic.lessons);
      return {
        slug,
        title,
        summary,
        started: lessons.some((lesson) => lesson.load),
        done: lessons.filter((lesson) => this.progress.isDone(lesson.slug)).length,
        total: lessons.length,
      };
    }),
  );
}

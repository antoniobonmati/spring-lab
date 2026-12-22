import { RenderMode, ServerRoute } from '@angular/ssr';
import { LEVELS } from './curriculum';

export const serverRoutes: ServerRoute[] = [
  {
    path: 'learn/:level',
    renderMode: RenderMode.Prerender,
    getPrerenderParams: async () => LEVELS.map((level) => ({ level: level.slug })),
  },
  {
    path: 'learn/:topic/:lesson',
    renderMode: RenderMode.Prerender,
    // One page for each written lesson.
    getPrerenderParams: async () =>
      LEVELS.flatMap((level) => level.groups)
        .flatMap((group) => group.topics)
        .flatMap((topic) =>
          topic.lessons
            .filter((lesson) => lesson.load)
            .map((lesson) => ({ topic: topic.slug, lesson: lesson.slug })),
        ),
  },
  {
    path: '**',
    renderMode: RenderMode.Prerender,
  },
];

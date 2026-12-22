// The curriculum: the only list of levels, topics and lessons in the site.
import { CONSOLIDATION } from './curriculum/consolidation';
import { DEEP_KNOWLEDGE } from './curriculum/deep-knowledge';
import { FIRST_STEPS } from './curriculum/first-steps';
import { Level } from './curriculum/level';

export type { Level, Topic, TopicGroup } from './curriculum/level';

/** From beginner to expert, in order. */
export const LEVELS: readonly Level[] = [FIRST_STEPS, CONSOLIDATION, DEEP_KNOWLEDGE];

/** The level at /learn/:level. */
export function findLevel(slug: string): Level | undefined {
  return LEVELS.find((level) => level.slug === slug);
}

/** The lesson at /learn/:topic/:lesson, if it is written. */
export function findLesson(topicSlug: string, lessonSlug: string) {
  for (const level of LEVELS) {
    const topic = level.groups.flatMap((group) => group.topics).find((t) => t.slug === topicSlug);
    const index = topic?.lessons.findIndex((lesson) => lesson.slug === lessonSlug) ?? -1;
    const lesson = topic?.lessons[index];
    if (topic && lesson?.load) {
      return { level, topic, lesson, number: index + 1, load: lesson.load };
    }
  }
  return undefined;
}

// What the done lessons mean: how many there are, and which lesson to go on with. Pure functions
// over the levels they are given, so their tests can use a small registry of their own.
import type { Lesson, Level, Topic } from './curriculum/level';

type IsDone = (slug: string) => boolean;

const topicsOf = (level: Level): readonly Topic[] => level.groups.flatMap((group) => group.topics);

/** The lessons of a level, in syllabus order. The final project is not counted. */
export const lessonsOf = (level: Level): readonly Lesson[] =>
  topicsOf(level).flatMap((topic) => topic.lessons);

export function countDone(lessons: readonly Lesson[], isDone: IsDone): number {
  return lessons.filter((lesson) => isDone(lesson.slug)).length;
}

/** Written, and not done yet. */
const isPending = (lesson: Lesson, isDone: IsDone) => !!lesson.load && !isDone(lesson.slug);

/** The lesson a topic opens: its first pending one, or else its first written one. */
export function openingLesson(topic: Topic, isDone: IsDone): Lesson | undefined {
  return (
    topic.lessons.find((lesson) => isPending(lesson, isDone)) ??
    topic.lessons.find((lesson) => lesson.load)
  );
}

/**
 * The done and total lessons of the levels, and the one to continue with: the first pending one
 * after the latest done in syllabus order, or else the first pending one of all.
 */
export function syllabusProgress(levels: readonly Level[], isDone: IsDone) {
  const entries = levels
    .flatMap(topicsOf)
    .flatMap((topic) => topic.lessons.map((lesson) => ({ topic, lesson })));
  const lessons = entries.map((entry) => entry.lesson);
  const latest = lessons.map((lesson) => isDone(lesson.slug)).lastIndexOf(true);
  const pending = ({ lesson }: (typeof entries)[number]) => isPending(lesson, isDone);
  return {
    done: countDone(lessons, isDone),
    total: lessons.length,
    next: entries.slice(latest + 1).find(pending) ?? entries.find(pending),
  };
}

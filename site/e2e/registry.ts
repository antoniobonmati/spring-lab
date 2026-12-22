// The registry, so the tests compare what is rendered with what the registry implies instead
// of repeating which lessons are written.
import { LEVELS } from '../src/app/curriculum';
import type { Level, Topic } from '../src/app/curriculum';

/** The topics of a level's syllabus, without the final project. */
const topicsOf = (level: Level): readonly Topic[] => level.groups.flatMap((group) => group.topics);

/** Every topic a level page shows, in order: the groups' topics and the final project. */
const topicsOnPage = (level: Level): readonly Topic[] => [...topicsOf(level), level.finalProject];

/** The lessons of a level. */
const lessonsOf = (level: Level) => topicsOf(level).flatMap((topic) => topic.lessons);

export { LEVELS, lessonsOf, topicsOf, topicsOnPage };

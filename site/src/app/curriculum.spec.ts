import { findLesson, findLevel, LEVELS } from './curriculum';

const topicsOf = (level: (typeof LEVELS)[number]) => level.groups.flatMap((group) => group.topics);
const topics = LEVELS.flatMap(topicsOf);

describe('curriculum registry', () => {
  it('goes from first steps to deep knowledge, each level with its own syllabus', () => {
    expect(
      LEVELS.map((level) => ({
        title: level.title,
        groups: level.groups.map((group) => group.topics.length),
        lessons: topicsOf(level).flatMap((topic) => topic.lessons).length,
        finalProject: level.finalProject.title,
      })),
    ).toEqual([
      { title: 'First steps', groups: [3, 3, 3], lessons: 33, finalProject: 'Final project' },
      { title: 'Consolidation', groups: [3, 3, 3], lessons: 35, finalProject: 'Final project' },
      { title: 'Deep knowledge', groups: [3, 3, 3], lessons: 37, finalProject: 'Final project' },
    ]);
  });

  it('has unique level, topic and lesson slugs', () => {
    const all = [...topics, ...LEVELS.map((level) => level.finalProject)];
    const levelSlugs = LEVELS.map((level) => level.slug);
    const topicSlugs = all.map((topic) => topic.slug);
    const lessonSlugs = all.flatMap((topic) => topic.lessons.map((lesson) => lesson.slug));
    expect(new Set(levelSlugs).size).toBe(levelSlugs.length);
    expect(new Set(topicSlugs).size).toBe(topicSlugs.length);
    expect(new Set(lessonSlugs).size).toBe(lessonSlugs.length);
  });

  it('finds a level by its address, and nothing else', () => {
    expect(findLevel('consolidation')?.title).toBe('Consolidation');
    expect(findLevel('beans')).toBeUndefined();
  });

  it('resolves every written lesson to its component', async () => {
    const written = topics.flatMap((topic) => topic.lessons).filter((lesson) => lesson.load);

    expect(written.length).toBeGreaterThan(0);
    for (const lesson of written) {
      await expect(lesson.load?.()).resolves.toBeTypeOf('function');
    }
  });

  it('finds a written lesson by its address, and nothing else', () => {
    for (const topic of topics) {
      for (const [number, lesson] of topic.lessons.entries()) {
        const found = findLesson(topic.slug, lesson.slug);
        if (lesson.load) {
          expect(found?.lesson.title).toBe(lesson.title);
          expect(found?.number).toBe(number + 1);
        } else {
          // A lesson that is not written yet is never found.
          expect(found).toBeUndefined();
        }
      }
    }

    const found = findLesson('beans', 'how-many-objects');

    expect(found?.level.title).toBe('Deep knowledge');
    expect(found?.topic.title).toBe('Beans and scopes');
    expect(found?.lesson.title).toBe('One bean, how many objects?');
    expect(found?.number).toBe(1);
    expect(findLesson('proxies', 'how-many-objects')).toBeUndefined();
    expect(findLesson('no-such-topic', 'how-many-objects')).toBeUndefined();
  });
});

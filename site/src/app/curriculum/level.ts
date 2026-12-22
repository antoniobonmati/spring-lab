import { Type } from '@angular/core';

export interface Lesson {
  readonly slug: string;
  readonly title: string;
  /**
   * Loads the lesson's component, in its own file, when somebody opens it. A lesson without
   * it is not written yet and is never linked.
   */
  readonly load?: () => Promise<Type<unknown>>;
}

export interface Topic {
  readonly slug: string;
  readonly title: string;
  readonly question: string;
  readonly lessons: readonly Lesson[];
}

export interface TopicGroup {
  readonly title: string;
  readonly topics: readonly Topic[];
}

export interface Level {
  readonly slug: string;
  readonly title: string;
  readonly summary: string;
  readonly groups: readonly TopicGroup[];
  readonly finalProject: Topic;
}

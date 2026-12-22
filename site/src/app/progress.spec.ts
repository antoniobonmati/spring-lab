import { TestBed } from '@angular/core/testing';
import { Progress } from './progress';

/** A new visit: a new app that only has what the browser stored. */
function reload(): Progress {
  TestBed.resetTestingModule();
  return TestBed.inject(Progress);
}

describe('Progress', () => {
  afterEach(() => {
    vi.restoreAllMocks();
    localStorage.clear();
  });

  it('saves a done lesson and restores it after the first render', () => {
    TestBed.inject(Progress).complete('how-many-objects');

    const progress = reload();
    // The first client render must match the prerendered page, which knows nothing.
    expect(progress.isDone('how-many-objects')).toBe(false);
    TestBed.tick();
    expect(progress.isDone('how-many-objects')).toBe(true);
    expect(progress.isDone('born-used-destroyed')).toBe(false);
  });

  it('keeps earlier lessons when a lesson is completed before they were read', () => {
    TestBed.inject(Progress).complete('first');

    reload().complete('second');

    const progress = reload();
    TestBed.tick();
    expect(progress.isDone('first')).toBe(true);
    expect(progress.isDone('second')).toBe(true);
  });

  it('lasts for the visit when storage throws', () => {
    const denied = () => {
      throw new DOMException('denied', 'SecurityError');
    };
    const read = vi.spyOn(Storage.prototype, 'getItem').mockImplementation(denied);
    const write = vi.spyOn(Storage.prototype, 'setItem').mockImplementation(denied);
    const progress = TestBed.inject(Progress);
    TestBed.tick();

    progress.complete('how-many-objects');

    expect(progress.isDone('how-many-objects')).toBe(true);
    expect(read).toHaveBeenCalled();
    expect(write).toHaveBeenCalled();
  });

  it('lasts for the visit when there is no storage', () => {
    vi.spyOn(window, 'localStorage', 'get').mockReturnValue(undefined as unknown as Storage);
    const progress = TestBed.inject(Progress);
    TestBed.tick();

    progress.complete('how-many-objects');

    expect(progress.isDone('how-many-objects')).toBe(true);
  });

  it.each(['{', 'null', '"how-many-objects"', '{"how-many-objects":true}', '[1,2]'])(
    'ignores stored data it cannot read: %s',
    (stored) => {
      localStorage.setItem('spring-lab:done', stored);

      const progress = TestBed.inject(Progress);
      TestBed.tick();

      expect(progress.isDone('how-many-objects')).toBe(false);
      progress.complete('how-many-objects');
      expect(progress.isDone('how-many-objects')).toBe(true);
      expect(localStorage.getItem('spring-lab:done')).toBe('["how-many-objects"]');
    },
  );
});

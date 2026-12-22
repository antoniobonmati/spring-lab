import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { OpeningQuestion } from './opening-question';

async function render() {
  TestBed.configureTestingModule({ providers: [provideRouter([])] });
  const fixture = TestBed.createComponent(OpeningQuestion);
  await fixture.whenStable();
  const host: HTMLElement = fixture.nativeElement;
  const buttons = () => [...host.querySelectorAll('button')];
  return {
    async answer(choice: number) {
      buttons()[choice - 1]?.click();
      await fixture.whenStable();
    },
    users: () => [...host.querySelectorAll('li b')].map((badge) => badge.textContent?.trim()),
    reply: () =>
      host.querySelector('[aria-live="polite"]')?.textContent?.replace(/\s+/g, ' ').trim(),
    pressed: () => buttons().map((button) => button.getAttribute('aria-pressed')),
    link: () => host.querySelector('a'),
  };
}

const why =
  'Spring makes a prototype each time something asks, and only the two constructors ask, once each. A request asks for nothing.';

describe('OpeningQuestion', () => {
  it('confirms the right answer and numbers the two users', async () => {
    const question = await render();
    expect(question.users()).toEqual(['?', '?']);
    expect(question.reply()).toBe('Take a guess. Being wrong is the useful part.');

    await question.answer(2);

    expect(question.users()).toEqual(['#1', '#2']);
    expect(question.reply()).toContain('Right, two.');
    expect(question.reply()).toContain(why);
    expect(question.pressed()).toEqual(['false', 'true', 'false']);
  });

  it('corrects a wrong answer', async () => {
    const question = await render();

    await question.answer(3);

    expect(question.users()).toEqual(['#1', '#2']);
    expect(question.reply()).toContain('It is two, not three.');
    expect(question.reply()).toContain(why);
    expect(question.pressed()).toEqual(['false', 'false', 'true']);
  });

  it('lets the visitor answer again', async () => {
    const question = await render();

    await question.answer(1);
    expect(question.reply()).toContain('It is two, not one.');

    await question.answer(2);
    expect(question.reply()).toContain('Right, two.');
    expect(question.reply()).not.toContain('not one');
    expect(question.pressed()).toEqual(['false', 'true', 'false']);
  });

  it('links to the lesson once answered', async () => {
    const question = await render();
    expect(question.link()).toBeNull();

    await question.answer(1);

    expect(question.link()?.textContent?.trim()).toBe('See it run');
    expect(question.link()?.getAttribute('href')).toBe('/learn/beans/how-many-objects');
  });
});

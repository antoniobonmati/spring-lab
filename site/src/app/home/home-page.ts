import { Component } from '@angular/core';
import { LevelList } from './level-list';
import { OpeningQuestion } from './opening-question';
import { YourProgress } from './your-progress';

@Component({
  selector: 'app-home-page',
  imports: [LevelList, OpeningQuestion, YourProgress],
  template: `
    <app-opening-question />
    <div class="intro">
      <h2>From your first endpoint to expert</h2>
      <p>
        Predict the result, then replay what a real Spring application did. Free, no account. Your
        progress stays in this browser.
      </p>
    </div>
    <app-your-progress />
    <app-level-list />
  `,
  styles: `
    :host {
      display: block;
      max-width: 1440px;
      margin: auto;
      padding: clamp(4px, 1vw, 12px) clamp(16px, 4vw, 56px) 72px;
    }

    .intro {
      max-width: 42rem;
      margin: clamp(48px, 8vw, 88px) auto 0;
      text-align: center;
    }

    h2 {
      font-size: clamp(2.1rem, 4.4vw, 3.4rem);
      line-height: 1.08;
      letter-spacing: -0.025em;
      text-wrap: balance;
    }

    p {
      max-width: 36rem;
      margin: 18px auto 26px;
      color: var(--soft);
      font-size: 1.1rem;
    }

    @media (max-width: 860px) {
      .intro {
        margin-inline: 0;
        text-align: left;
      }

      p {
        margin-inline: 0;
      }
    }
  `,
})
export class HomePage {}

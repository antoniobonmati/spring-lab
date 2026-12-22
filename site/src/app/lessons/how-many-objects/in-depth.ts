import { Component } from '@angular/core';
import { CodeSample } from '../../lesson/code-sample';

@Component({
  selector: 'app-in-depth',
  imports: [CodeSample],
  templateUrl: './in-depth.html',
  styles: `
    :host {
      display: block;
      grid-column: 1 / -1;
      margin-top: 48px;
    }

    /* Two columns read top to bottom; one on phones. */
    div {
      columns: 2;
      column-gap: clamp(28px, 4vw, 64px);
      margin-top: 12px;
    }

    section {
      display: grid;
      gap: 12px;
      padding-bottom: 28px;
      break-inside: avoid;
    }

    h2 {
      font-size: 1.7rem;
    }

    h3 {
      font-size: 1.2rem;
      line-height: 1.3;
    }

    ul {
      display: grid;
      gap: 6px;
      padding-left: 20px;
      list-style: disc;
    }

    @media (max-width: 860px) {
      div {
        columns: 1;
      }
    }
  `,
})
export class InDepth {
  protected readonly providerCode = `@Component
public class CartPanel {

    private final ObjectProvider<CartStore> carts;

    CartPanel(ObjectProvider<CartStore> carts) {
        this.carts = carts;
    }

    void add(String item) {
        // A new prototype every time.
        CartStore cart = carts.getObject();
        cart.add(item);
    }
}`;

  protected readonly noProxyCode = `@Bean
@Scope("request") // no proxy: the application does not start
CartStore cartStore() {
    return new CartStore(1);
}`;
}

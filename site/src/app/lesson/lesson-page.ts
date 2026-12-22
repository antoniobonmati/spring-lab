import { NgComponentOutlet } from '@angular/common';
import { Component, computed, inject, input, Type } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { findLesson } from '../curriculum';
import { Progress } from '../progress';

@Component({
  selector: 'app-lesson-page',
  imports: [NgComponentOutlet, RouterLink, RouterLinkActive],
  templateUrl: './lesson-page.html',
  styleUrl: './lesson-page.css',
})
export class LessonPage {
  protected readonly progress = inject(Progress);

  // The router fills these from the address and from the route's resolved data.
  readonly topic = input.required<string>();
  readonly lesson = input.required<string>();
  readonly body = input.required<Type<unknown>>();

  protected readonly current = computed(() => findLesson(this.topic(), this.lesson()));
}

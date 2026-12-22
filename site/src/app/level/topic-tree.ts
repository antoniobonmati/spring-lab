import { Component, input } from '@angular/core';
import { Topic, TopicGroup } from '../curriculum';
import { TopicLeaf } from './topic-leaf';

@Component({
  selector: 'app-topic-tree',
  imports: [TopicLeaf],
  host: { role: 'region', 'aria-label': 'Topics' },
  templateUrl: './topic-tree.html',
  styleUrl: './topic-tree.css',
})
export class TopicTree {
  readonly groups = input.required<readonly TopicGroup[]>();
  readonly finalProject = input.required<Topic>();
}

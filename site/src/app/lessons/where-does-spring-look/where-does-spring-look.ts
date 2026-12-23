import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

const STARTS = 'It starts and answers';
const FAILS = 'It does not start';
const GUESSES = [STARTS, 'It starts, but /hello fails', FAILS] as const;
type Guess = (typeof GUESSES)[number];

const PLACES = [
  { value: 'same', label: 'Beside HelloApplication' },
  { value: 'inside', label: 'In a folder inside it' },
  { value: 'beside', label: 'In a folder next door' },
] as const;
type Place = (typeof PLACES)[number]['value'];

/** The folders of some recorded files, each with the files in it and how deep it is. */
function tree(files: readonly string[]) {
  const folders = [...new Set(files.map((file) => file.slice(0, file.lastIndexOf('/'))))].sort();
  return folders.map((path) => ({
    path,
    name: path.slice(path.lastIndexOf('/') + 1),
    depth: path.split('/').length - 1,
    files: files
      .filter((file) => file.slice(0, file.lastIndexOf('/')) === path)
      .map((file) => file.slice(path.length + 1)),
  }));
}

@Component({
  selector: 'app-where-does-spring-look',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './where-does-spring-look.html',
  styleUrls: ['../../lesson/lesson.css', './where-does-spring-look.css'],
})
export class WhereDoesSpringLook {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly guesses = GUESSES;
  protected readonly places = PLACES;
  protected readonly springBoot = recording.springBoot;
  protected readonly solutionTree = tree(recording.solutionFiles);
  protected readonly solutionGreeterCode = recording.solutionGreeter;
  protected readonly solutionGuestListCode = recording.solutionGuestList;

  protected readonly place = signal<Place>('beside');
  protected readonly guess = signal<Guess | null>(null);
  /** The guess the run answered; null before the run, and again after Greeter moves. */
  protected readonly answered = signal<Guess | null>(null);

  protected readonly run = computed(() => recording[this.place()]);
  /** The folder of HelloApplication with what is inside it, then every other folder. */
  protected readonly areas = computed(() => {
    const folders = tree(this.run().files);
    const searched = folders.filter((folder) => folder.path.split('/')[0] === 'hello');
    return [
      { searched: true, folders: searched },
      { searched: false, folders: folders.filter((folder) => !searched.includes(folder)) },
    ].filter((area) => area.folders.length);
  });
  protected readonly right = computed(() => (this.run().problem ? FAILS : STARTS));

  protected move(place: Place): void {
    this.place.set(place);
    this.guess.set(null);
    this.answered.set(null);
  }

  protected start(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.answered.set(guess);
    this.progress.complete(this.slug());
  }
}

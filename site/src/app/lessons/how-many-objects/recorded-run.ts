import recording from './recording.json';

export const SCOPES = ['singleton', 'prototype', 'request'] as const;
export type Scope = (typeof SCOPES)[number];

/** What one HTTP request did: the store each class used, and what the header showed. */
export interface RecordedRequest {
  readonly panelStore: number;
  readonly headerStore: number;
  readonly shown: number;
}

/** What Spring did with one scope. Written by HowManyObjectsTest in runs/, never by hand. */
export interface RecordedRun {
  readonly createdAtStartup: number;
  readonly created: number;
  readonly requests: readonly RecordedRequest[];
  readonly config: string;
}

export const RUNS: Readonly<Record<Scope, RecordedRun>> = recording.runs;
export const {
  springBoot: SPRING_BOOT,
  store: STORE_CODE,
  panel: PANEL_CODE,
  freshPanel: FRESH_PANEL_CODE,
  withoutProxy: WITHOUT_PROXY_CODE,
  visitCounter: VISIT_COUNTER_CODE,
  leftPage: LEFT_PAGE_CODE,
  rightPage: RIGHT_PAGE_CODE,
} = recording;

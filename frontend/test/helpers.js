// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Brian Lantz

import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'
import { vi } from 'vitest'

const html = readFileSync(resolve(__dirname, '../index.html'), 'utf8')
const markup = html.slice(html.indexOf('<body>') + 6, html.indexOf('<script'))

export const CHOICES = {
  topics: [
    { id: 'star-trek', label: 'Star Trek', emoji: '🖖' },
    { id: 'marvel', label: 'Marvel <&">', emoji: '🦸' },
  ],
  levels: [
    { id: 'easy', label: 'Easy', size: 10, words: 8, hint: 'Across and down' },
    { id: 'hard', label: 'Hard', size: 16, words: 18, hint: 'Every direction, backwards too' },
  ],
}

/** A 4 × 4 puzzle: WORF and DATA across, BORG backwards along the last row. */
export const PUZZLE = {
  topic: 'star-trek',
  level: 'easy',
  seed: 7,
  size: 4,
  rows: ['WORF', 'AKBC', 'DATA', 'GROB'],
  words: [
    { label: 'Borg', letters: 'BORG', row: 3, col: 3, rowStep: 0, colStep: -1 },
    { label: 'Data', letters: 'DATA', row: 2, col: 0, rowStep: 0, colStep: 1 },
    { label: 'Worf', letters: 'WORF', row: 0, col: 0, rowStep: 0, colStep: 1 },
  ],
}

export const PUZZLE_URL = 'GET /api/puzzle?topic=star-trek&level=easy'

/** A fetch Response stand-in. */
export function reply(body, { status = 200 } = {}) {
  return {
    ok: status >= 200 && status < 300,
    status,
    json: () => (body instanceof Error ? Promise.reject(body) : Promise.resolve(body)),
  }
}

/**
 * Fresh page + fresh module state, at the address "/" + search. `routes` maps "METHOD path" to a
 * reply, an Error (the fetch fails) or an array of those used in turn (the last one repeats).
 * /api/choices and the Star Trek easy puzzle are answered unless a route says otherwise.
 */
export async function boot(routes = {}, search = '') {
  document.body.innerHTML = markup
  history.replaceState(null, '', `/${search}`)
  const all = { 'GET /api/choices': reply(CHOICES), [PUZZLE_URL]: reply(PUZZLE), ...routes }
  const turns = {}
  const fetchMock = vi.fn(async url => {
    const key = `GET ${url}`
    if (!(key in all)) throw new Error(`unexpected fetch ${key}`)
    let r = all[key]
    if (Array.isArray(r)) {
      turns[key] = turns[key] ?? 0
      r = r[Math.min(turns[key]++, r.length - 1)]
    }
    if (r instanceof Error) throw r
    return r
  })
  vi.stubGlobal('fetch', fetchMock)
  vi.resetModules()
  const app = await import('../src/app.js')
  await app.start()
  return { app, fetchMock }
}

export const $ = id => document.getElementById(id)
export const visible = id => !$(id).classList.contains('hidden')
export const text = id => $(id).textContent

/** Lets pending promise callbacks run. */
export const flush = async () => {
  for (let i = 0; i < 20; i++) await Promise.resolve()
}

export const cell = (r, c) => document.querySelector(`#grid [data-r="${r}"][data-c="${c}"]`)

/** The grid's letters with this class, in reading order. */
export const marked = cls => [...document.querySelectorAll(`#grid .${cls}`)].map(c => c.textContent).join('')

/** A pointer event on `on`, with the pointer over `over` (null: over nothing). */
export function pointer(type, on, over = on) {
  document.elementFromPoint = vi.fn(() => over)
  on.dispatchEvent(new MouseEvent(type, { bubbles: true, cancelable: true }))
}

/** Presses on one square, moves to another and lets go there. */
export function drag(from, to) {
  pointer('pointerdown', from)
  pointer('pointermove', $('grid'), to)
  pointer('pointerup', window, to)
}

/** Presses and lets go on one square. */
export function tap(square) {
  pointer('pointerdown', square)
  pointer('pointerup', window, square)
}

/** Makes the default puzzle from the form. */
export async function make() {
  $('btn-make').click()
  await flush()
}

// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Brian Lantz

// Word Search's page: pick a topic and a level, then solve the puzzle (drag across a word, or tap
// its first and last letters), print it, or ask for the answers. A puzzle's address (topic, level,
// seed) brings the same puzzle back.

const el = id => document.getElementById(id)

/**
 * A path of this app, from the folder its page is served in: "/api/puzzle" at the top of a site,
 * "/wordsearch/api/puzzle" behind a reverse proxy that serves the app under "/wordsearch/".
 */
export function api(path, base = document.baseURI) {
  const url = new URL(path, base)
  return url.pathname + url.search
}

function escHtml(s) {
  return String(s)
    .replace(/&/g, '&amp;').replace(/</g, '&lt;')
    .replace(/>/g, '&gt;').replace(/"/g, '&quot;')
}

async function getJson(path) {
  let res
  try {
    res = await fetch(api(path))
  } catch {
    throw new Error('The server can’t be reached. Try again in a moment.')
  }
  const body = await res.json().catch(() => ({}))
  if (!res.ok) throw new Error(body.error || `Something went wrong (${res.status}).`)
  return body
}

function showError(message) {
  el('error-box').textContent = message
  el('error-box').classList.remove('hidden')
}

function show(panel) {
  for (const p of ['form', 'puzzle']) el(`panel-${p}`).classList.toggle('hidden', p !== panel)
}

// ── Choosing ─────────────────────────────────────────────────────────────────

let choices = { topics: [], levels: [] }
let topic = ''
let level = ''

function renderChoices() {
  el('topics').innerHTML = choices.topics.map(t =>
    `<button type="button" class="choice${t.id === topic ? ' selected' : ''}" data-id="${escHtml(t.id)}">` +
    `<span class="choice-emoji">${escHtml(t.emoji)}</span>${escHtml(t.label)}</button>`).join('')
  el('levels').innerHTML = choices.levels.map(l =>
    `<button type="button" class="choice${l.id === level ? ' selected' : ''}" data-id="${escHtml(l.id)}">` +
    `${escHtml(l.label)}</button>`).join('')
  const l = choices.levels.find(x => x.id === level)
  el('level-hint').textContent = l ? `${l.words} words in a ${l.size} × ${l.size} grid. ${l.hint}.` : ''
}

function choose(e, set) {
  const button = e.target.closest('.choice')
  if (!button) return
  set(button.dataset.id)
  renderChoices()
}

// ── The puzzle ───────────────────────────────────────────────────────────────

let puzzle = null
let found = new Set()
let from = null
let dragging = false

/** How many colours found words take in turn (styles.css: [data-tint]). */
export const TINTS = 8

/** The squares from one to another in a straight line, or null when they are not in line. */
export function line(a, b) {
  const dr = b.r - a.r
  const dc = b.c - a.c
  if (dr !== 0 && dc !== 0 && Math.abs(dr) !== Math.abs(dc)) return null
  const n = Math.max(Math.abs(dr), Math.abs(dc))
  return Array.from({ length: n + 1 }, (_, i) => ({ r: a.r + i * Math.sign(dr), c: a.c + i * Math.sign(dc) }))
}

const square = at => el('grid').querySelector(`[data-r="${at.r}"][data-c="${at.c}"]`)

function squareOf(target) {
  const cell = target instanceof Element ? target.closest('.cell') : null
  return cell ? { r: Number(cell.dataset.r), c: Number(cell.dataset.c) } : null
}

const same = (a, b) => a.r === b.r && a.c === b.c

/** Marks the squares being picked. */
function picking(squares) {
  for (const c of el('grid').querySelectorAll('.picking')) c.classList.remove('picking')
  for (const at of squares) square(at).classList.add('picking')
}

/** How many pieces of paper fall when a puzzle is finished. */
export const PIECES = 60

function status() {
  const all = puzzle.words.length
  el('status').textContent = `Puzzle ${puzzle.seed} · ${found.size} of ${all} found`
}

/** Where a finished puzzle is told: above the grid, and again below the words, over the buttons. */
const DONE = ['done', 'done-foot']

/** The last word is found: says so above the grid and over the buttons, and drops paper over the page. */
function finished() {
  for (const id of DONE) {
    el(`${id}-sub`).textContent = `All ${puzzle.words.length} words. Well done!`
    el(id).classList.remove('hidden')
  }
  el('grid').classList.add('won')
  // Spread by the piece's number, not by chance: across the page, in the words' colours, a few at a time.
  el('confetti').innerHTML = Array.from({ length: PIECES }, (_, i) =>
    `<i data-tint="${i % TINTS}" style="left:${(i * 37) % 100}%;animation-delay:${(i % 12) * 70}ms;animation-duration:${1800 + (i % 7) * 220}ms"></i>`).join('')
}

/** A new puzzle, or none: nothing is finished. */
function unfinished() {
  for (const id of DONE) el(id).classList.add('hidden')
  el('grid').classList.remove('won')
  el('confetti').innerHTML = ''
}

function renderPuzzle() {
  const t = choices.topics.find(x => x.id === puzzle.topic)
  const l = choices.levels.find(x => x.id === puzzle.level)
  el('puzzle-title').textContent = `${t.label} · ${l.label}`
  el('grid').style.gridTemplateColumns = `repeat(${puzzle.size}, 1fr)`
  el('grid').innerHTML = puzzle.rows.map((row, r) =>
    [...row].map((letter, c) => `<span class="cell" data-r="${r}" data-c="${c}">${letter}</span>`).join('')).join('')
  el('words').innerHTML = puzzle.words.map(w =>
    `<li data-letters="${w.letters}">${escHtml(w.label)}</li>`).join('')
  el('btn-answers').disabled = false
  status()
}

/** Takes the squares from one to another as a guess: a hidden word, either way round, is found. */
function guess(a, b) {
  const squares = line(a, b)
  if (!squares) return
  const text = squares.map(at => square(at).textContent).join('')
  const back = [...text].reverse().join('')
  const word = puzzle.words.find(w => !found.has(w.letters) && (w.letters === text || w.letters === back))
  if (!word) return
  // Each found word gets the next colour, so words side by side or crossing stay apart.
  const tint = String(found.size % TINTS)
  found.add(word.letters)
  const entry = el('words').querySelector(`[data-letters="${word.letters}"]`)
  for (const mark of [...squares.map(square), entry]) {
    mark.classList.add('found')
    mark.dataset.tint = tint
  }
  status()
  if (found.size === puzzle.words.length) finished()
}

function down(e) {
  const at = squareOf(e.target)
  if (!at) return
  e.preventDefault()
  if (from && !same(from, at)) {
    // The second tap: the word's other end.
    guess(from, at)
    from = null
    picking([])
    return
  }
  from = at
  dragging = true
  picking([at])
}

function move(e) {
  if (!dragging) return
  const at = squareOf(document.elementFromPoint(e.clientX, e.clientY))
  if (at) picking(line(from, at) || [from])
}

function up(e) {
  if (!dragging) return
  dragging = false
  const at = squareOf(document.elementFromPoint(e.clientX, e.clientY))
  // Let go on another square: a drag. On the same one: a tap, and the next tap ends the word.
  if (at && !same(from, at)) {
    guess(from, at)
    from = null
    picking([])
  }
}

function cancel() {
  dragging = false
  from = null
  picking([])
}

function answers() {
  for (const w of puzzle.words.filter(x => !found.has(x.letters))) {
    for (let i = 0; i < w.letters.length; i++) {
      square({ r: w.row + i * w.rowStep, c: w.col + i * w.colStep }).classList.add('answer')
    }
    el('words').querySelector(`[data-letters="${w.letters}"]`).classList.add('shown')
  }
  el('btn-answers').disabled = true
}

async function load(seed) {
  el('error-box').classList.add('hidden')
  const q = new URLSearchParams({ topic, level })
  if (seed) q.set('seed', seed)
  try {
    puzzle = await getJson(`api/puzzle?${q}`)
  } catch (e) {
    showError(e.message)
    show('form')
    return
  }
  found = new Set()
  cancel()
  unfinished()
  renderPuzzle()
  show('puzzle')
  history.replaceState(null, '', `?topic=${puzzle.topic}&level=${puzzle.level}&seed=${puzzle.seed}`)
}

function change() {
  unfinished()
  show('form')
  history.replaceState(null, '', location.pathname)
}

export async function start() {
  el('topics').addEventListener('click', e => choose(e, id => { topic = id }))
  el('levels').addEventListener('click', e => choose(e, id => { level = id }))
  el('btn-make').addEventListener('click', () => load())
  el('btn-new').addEventListener('click', () => load())
  el('btn-again').addEventListener('click', () => load())
  el('btn-print').addEventListener('click', () => window.print())
  el('btn-answers').addEventListener('click', answers)
  el('btn-change').addEventListener('click', change)
  el('grid').addEventListener('pointerdown', down)
  el('grid').addEventListener('pointermove', move)
  window.addEventListener('pointerup', up)
  window.addEventListener('pointercancel', cancel)

  try {
    choices = await getJson('api/choices')
  } catch (e) {
    showError(e.message)
    return
  }
  const asked = new URLSearchParams(location.search)
  topic = asked.get('topic') || choices.topics[0].id
  level = asked.get('level') || choices.levels[0].id
  renderChoices()
  if (asked.get('topic')) await load(asked.get('seed'))
}

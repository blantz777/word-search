// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Brian Lantz

import { describe, expect, it, vi } from 'vitest'
import {
  $, CHOICES, PUZZLE, PUZZLE_URL, boot, cell, drag, flush, make, marked, pointer, reply, tap, text, visible,
} from './helpers.js'

describe('the form', () => {
  it('offers the topics and levels, the first of each chosen', async () => {
    await boot()
    expect([...$('topics').children].map(b => b.textContent)).toEqual(['🖖Star Trek', '🦸Marvel <&">'])
    expect($('topics').querySelector('.selected').dataset.id).toBe('star-trek')
    expect($('levels').querySelector('.selected').dataset.id).toBe('easy')
    expect(text('level-hint')).toBe('8 words in a 10 × 10 grid. Across and down.')
    expect(visible('panel-form')).toBe(true)
    expect(visible('panel-puzzle')).toBe(false)
  })

  it('takes another topic and level', async () => {
    const { fetchMock } = await boot({ 'GET /api/puzzle?topic=marvel&level=hard': reply({ ...PUZZLE, topic: 'marvel', level: 'hard' }) })
    $('topics').querySelector('[data-id="marvel"] .choice-emoji').click()
    $('levels').querySelector('[data-id="hard"]').click()
    $('topics').click() // between the buttons: nothing changes
    expect($('topics').querySelector('.selected').dataset.id).toBe('marvel')
    expect(text('level-hint')).toBe('18 words in a 16 × 16 grid. Every direction, backwards too.')
    await make()
    expect(fetchMock).toHaveBeenLastCalledWith('/api/puzzle?topic=marvel&level=hard')
    expect(text('puzzle-title')).toBe('Marvel <&"> · Hard')
  })

  it('says so when the server can’t be reached', async () => {
    await boot({ 'GET /api/choices': new Error('offline') })
    expect(text('error-box')).toBe('The server can’t be reached. Try again in a moment.')
    expect(visible('error-box')).toBe(true)
    expect($('topics').children).toHaveLength(0)
  })

  it('shows the server’s own error, or its status', async () => {
    await boot({ [PUZZLE_URL]: [reply({ error: 'Too few words.' }, { status: 503 }), reply(new Error('not json'), { status: 500 }), reply(PUZZLE)] })
    await make()
    expect(text('error-box')).toBe('Too few words.')
    expect(visible('panel-form')).toBe(true)
    await make()
    expect(text('error-box')).toBe('Something went wrong (500).')
    await make()
    expect(visible('error-box')).toBe(false)
    expect(visible('panel-puzzle')).toBe(true)
  })

  it('finds its API under the folder the page is served in', async () => {
    const { app } = await boot()
    expect(app.api('api/puzzle?topic=a', 'https://www.example.net/wordsearch/')).toBe('/wordsearch/api/puzzle?topic=a')
    expect(app.api('api/choices')).toBe('/api/choices')
  })
})

describe('a puzzle', () => {
  it('shows the grid, the words and its address', async () => {
    await boot()
    await make()
    expect(visible('panel-puzzle')).toBe(true)
    expect(visible('panel-form')).toBe(false)
    expect(text('puzzle-title')).toBe('Star Trek · Easy')
    expect(text('status')).toBe('Puzzle 7 · 0 of 3 found')
    expect($('grid').children).toHaveLength(16)
    expect($('grid').style.gridTemplateColumns).toBe('repeat(4, 1fr)')
    expect(cell(1, 2).textContent).toBe('B')
    expect([...$('words').children].map(li => li.textContent)).toEqual(['Borg', 'Data', 'Worf'])
    expect(location.search).toBe('?topic=star-trek&level=easy&seed=7')
  })

  it('comes back from its address', async () => {
    const { fetchMock } = await boot(
      { 'GET /api/puzzle?topic=marvel&level=hard&seed=42': reply({ ...PUZZLE, topic: 'marvel', level: 'hard', seed: 42 }) },
      '?topic=marvel&level=hard&seed=42')
    expect(fetchMock).toHaveBeenLastCalledWith('/api/puzzle?topic=marvel&level=hard&seed=42')
    expect(text('status')).toBe('Puzzle 42 · 0 of 3 found')
    expect($('topics').querySelector('.selected').dataset.id).toBe('marvel')
    expect($('levels').querySelector('.selected').dataset.id).toBe('hard')
  })

  it('an address with a topic only gets the first level and a new seed', async () => {
    const { fetchMock } = await boot({}, '?topic=star-trek')
    expect(fetchMock).toHaveBeenLastCalledWith('/api/puzzle?topic=star-trek&level=easy')
    expect(visible('panel-puzzle')).toBe(true)
  })

  it('an address with a level that doesn’t exist ends at the form', async () => {
    await boot(
      { 'GET /api/puzzle?topic=star-trek&level=silly&seed=1': reply({ error: 'There is no such topic or level.' }, { status: 404 }) },
      '?topic=star-trek&level=silly&seed=1')
    expect(text('error-box')).toBe('There is no such topic or level.')
    expect(text('level-hint')).toBe('')
    expect(visible('panel-form')).toBe(true)
  })

  it('a drag across a word finds it', async () => {
    await boot()
    await make()
    pointer('pointerdown', cell(0, 0))
    expect(marked('picking')).toBe('W')
    pointer('pointermove', $('grid'), cell(0, 2))
    expect(marked('picking')).toBe('WOR')
    pointer('pointermove', $('grid'), cell(2, 1)) // not in line: only the start stays marked
    expect(marked('picking')).toBe('W')
    pointer('pointermove', $('grid'), null) // off the page: nothing changes
    expect(marked('picking')).toBe('W')
    pointer('pointerup', window, cell(0, 3))
    expect(marked('picking')).toBe('')
    expect(marked('found')).toBe('WORF')
    expect($('words').querySelector('.found').textContent).toBe('Worf')
    expect(text('status')).toBe('Puzzle 7 · 1 of 3 found')
  })

  it('a word is found from either end', async () => {
    await boot()
    await make()
    drag(cell(3, 0), cell(3, 3)) // reads GROB
    expect(marked('found')).toBe('GROB')
    drag(cell(2, 3), cell(2, 0)) // reads ATAD
    expect(marked('found')).toBe('DATAGROB')
    expect(text('status')).toBe('Puzzle 7 · 2 of 3 found')
  })

  it('a tap on the first letter and one on the last find it too', async () => {
    await boot()
    await make()
    tap(cell(2, 0))
    expect(marked('picking')).toBe('D')
    tap(cell(2, 0)) // the same square again: still waiting for the other end
    expect(marked('picking')).toBe('D')
    pointer('pointerdown', cell(2, 3))
    expect(marked('picking')).toBe('')
    expect(marked('found')).toBe('DATA')
    pointer('pointerup', window, cell(2, 3)) // the finger lifts: nothing more happens
    expect(text('status')).toBe('Puzzle 7 · 1 of 3 found')
  })

  it('letting go off the grid keeps the first letter for a tap', async () => {
    await boot()
    await make()
    pointer('pointerdown', cell(0, 0))
    pointer('pointerup', window, null)
    expect(marked('picking')).toBe('W')
    pointer('pointerdown', cell(0, 3))
    expect(marked('found')).toBe('WORF')
  })

  it('anything else finds nothing', async () => {
    await boot()
    await make()
    drag(cell(0, 0), cell(0, 2)) // WOR: not a word
    drag(cell(0, 0), cell(2, 1)) // not in line
    drag(cell(0, 0), cell(3, 3)) // a diagonal that spells nothing
    pointer('pointerdown', $('grid')) // between the squares
    pointer('pointermove', $('grid'), cell(0, 1)) // no press before it
    pointer('pointerup', window, cell(0, 1))
    expect(marked('found')).toBe('')
    expect(marked('picking')).toBe('')
    expect(text('status')).toBe('Puzzle 7 · 0 of 3 found')
  })

  it('each found word gets the next colour, in the grid and in the list', async () => {
    const { app } = await boot()
    await make()
    drag(cell(0, 0), cell(0, 3))
    drag(cell(2, 0), cell(2, 3))
    expect([cell(0, 0), cell(0, 3)].map(c => c.dataset.tint)).toEqual(['0', '0'])
    expect([cell(2, 0), cell(2, 3)].map(c => c.dataset.tint)).toEqual(['1', '1'])
    expect($('words').querySelector('[data-letters="WORF"]').dataset.tint).toBe('0')
    expect($('words').querySelector('[data-letters="DATA"]').dataset.tint).toBe('1')
    expect(cell(1, 0).dataset.tint).toBeUndefined()
    expect(app.TINTS).toBe(8)
  })

  it('a word counts once', async () => {
    await boot()
    await make()
    drag(cell(0, 0), cell(0, 3))
    drag(cell(0, 3), cell(0, 0))
    expect(text('status')).toBe('Puzzle 7 · 1 of 3 found')
  })

  it('says when every word is found', async () => {
    await boot()
    await make()
    drag(cell(0, 0), cell(0, 3))
    drag(cell(2, 0), cell(2, 3))
    expect(visible('done')).toBe(false)
    expect(visible('done-foot')).toBe(false)
    expect($('confetti').children).toHaveLength(0)
    drag(cell(3, 3), cell(3, 0))
    expect(text('status')).toBe('Puzzle 7 · 3 of 3 found')
    expect($('words').querySelectorAll('.found')).toHaveLength(3)
    expect(visible('done')).toBe(true)
    expect(text('done-sub')).toBe('All 3 words. Well done!')
    // The same again at the foot, between the words and the buttons
    expect(visible('done-foot')).toBe(true)
    expect(text('done-foot-sub')).toBe('All 3 words. Well done!')
    expect($('done-foot').previousElementSibling.id).toBe('words')
    expect($('done-foot').nextElementSibling.className).toBe('action-row')
    expect($('grid').classList.contains('won')).toBe(true)
  })

  it('drops paper over the page when the last word is found', async () => {
    const { app } = await boot()
    await make()
    drag(cell(0, 0), cell(0, 3))
    drag(cell(2, 0), cell(2, 3))
    drag(cell(3, 3), cell(3, 0))
    const pieces = [...$('confetti').children]
    expect(app.PIECES).toBe(60)
    expect(pieces).toHaveLength(60)
    expect(pieces[0].dataset.tint).toBe('0')
    expect(pieces[9].dataset.tint).toBe('1')
    expect(pieces[3].style.left).toBe('11%')
    expect(pieces[13].style.animationDelay).toBe('70ms')
    expect(pieces[8].style.animationDuration).toBe('2020ms')
  })

  it('another puzzle from the finished one starts clean', async () => {
    const { fetchMock } = await boot()
    await make()
    drag(cell(0, 0), cell(0, 3))
    drag(cell(2, 0), cell(2, 3))
    drag(cell(3, 3), cell(3, 0))
    $('btn-again').click()
    await flush()
    expect(fetchMock).toHaveBeenCalledTimes(3)
    expect(visible('done')).toBe(false)
    expect(visible('done-foot')).toBe(false)
    expect($('grid').classList.contains('won')).toBe(false)
    expect($('confetti').children).toHaveLength(0)
    expect(text('status')).toBe('Puzzle 7 · 0 of 3 found')
  })

  it('changing topic puts the finished puzzle away', async () => {
    await boot()
    await make()
    drag(cell(0, 0), cell(0, 3))
    drag(cell(2, 0), cell(2, 3))
    drag(cell(3, 3), cell(3, 0))
    $('btn-change').click()
    expect(visible('done')).toBe(false)
    expect(visible('done-foot')).toBe(false)
    expect($('confetti').children).toHaveLength(0)
  })

  it('a cancelled touch forgets the pick', async () => {
    await boot()
    await make()
    pointer('pointerdown', cell(0, 0))
    window.dispatchEvent(new Event('pointercancel'))
    expect(marked('picking')).toBe('')
    pointer('pointerdown', cell(0, 3)) // a first letter again, not the end of WORF
    expect(marked('picking')).toBe('F')
    expect(marked('found')).toBe('')
  })

  it('shows the answers still missing', async () => {
    await boot()
    await make()
    drag(cell(0, 0), cell(0, 3))
    $('btn-answers').click()
    expect(marked('answer')).toBe('DATAGROB')
    expect([...$('words').querySelectorAll('.shown')].map(li => li.textContent)).toEqual(['Borg', 'Data'])
    expect($('btn-answers').disabled).toBe(true)
    expect(text('status')).toBe('Puzzle 7 · 1 of 3 found')
  })

  it('prints', async () => {
    await boot()
    await make()
    window.print = vi.fn()
    $('btn-print').click()
    expect(window.print).toHaveBeenCalledOnce()
  })

  it('makes a new one of the same kind', async () => {
    const { fetchMock } = await boot({ [PUZZLE_URL]: [reply(PUZZLE), reply({ ...PUZZLE, seed: 8, rows: ['DATA', 'AKBC', 'WORF', 'GROB'] })] })
    await make()
    drag(cell(0, 0), cell(0, 3))
    $('btn-answers').click()
    $('btn-new').click()
    await flush()
    expect(fetchMock).toHaveBeenCalledTimes(3)
    expect(text('status')).toBe('Puzzle 8 · 0 of 3 found')
    expect(marked('found')).toBe('')
    expect(marked('answer')).toBe('')
    expect($('btn-answers').disabled).toBe(false)
    expect(location.search).toBe('?topic=star-trek&level=easy&seed=8')
  })

  it('goes back to the form for another topic', async () => {
    await boot()
    await make()
    $('btn-change').click()
    expect(visible('panel-form')).toBe(true)
    expect(visible('panel-puzzle')).toBe(false)
    expect(location.search).toBe('')
    expect(CHOICES.topics).toHaveLength(2)
  })
})

describe('line', () => {
  it('runs across, down, diagonally and backwards, and nowhere else', async () => {
    const { app } = await boot()
    expect(app.line({ r: 1, c: 1 }, { r: 1, c: 3 })).toEqual([{ r: 1, c: 1 }, { r: 1, c: 2 }, { r: 1, c: 3 }])
    expect(app.line({ r: 2, c: 0 }, { r: 0, c: 0 })).toEqual([{ r: 2, c: 0 }, { r: 1, c: 0 }, { r: 0, c: 0 }])
    expect(app.line({ r: 2, c: 2 }, { r: 0, c: 0 })).toEqual([{ r: 2, c: 2 }, { r: 1, c: 1 }, { r: 0, c: 0 }])
    expect(app.line({ r: 0, c: 2 }, { r: 2, c: 0 })).toEqual([{ r: 0, c: 2 }, { r: 1, c: 1 }, { r: 2, c: 0 }])
    expect(app.line({ r: 1, c: 1 }, { r: 1, c: 1 })).toEqual([{ r: 1, c: 1 }])
    expect(app.line({ r: 0, c: 0 }, { r: 1, c: 2 })).toBeNull()
  })
})

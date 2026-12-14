package com.lantz.wordsearch;

/**
 * A word to find.
 *
 * @param label as it is shown in the list: "Deanna Troi"
 * @param letters as it lies in the grid: "DEANNATROI"
 */
public record Word(String label, String letters) {}

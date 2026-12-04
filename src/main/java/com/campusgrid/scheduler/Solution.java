package com.campusgrid.scheduler;

/**
 * Result arrays are indexed like {@link Problem#sessions()}; day is -1 for a session that could not be placed.
 *
 * @param rooms   rooms[session][part]
 * @param placed  number of placed parts (classes)
 * @param quality 0-100 index of how well the soft preferences are met
 */
public record Solution(int[] day, int[] period, int[][] rooms, int placed, int quality) {}

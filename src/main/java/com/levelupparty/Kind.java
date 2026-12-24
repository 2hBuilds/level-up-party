package com.levelupparty;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * The kinds of lines besides the level, those that matter most first: a short party has no room for them all. Every party
 * has one of each, and what is left is drawn by weight.
 */
enum Kind
{
	/** The player's own name. */
	NAME(10),
	/** A joke about the skill: one a party. */
	SKILL(0),
	/** A long "Gzzzz". */
	GZ(20),
	/** The guest's own word, drawn out as long: "Moooooo!". */
	CRY(25),
	/** One of the guest's or the theme's lines. */
	PLAIN(45);

	/** Out of 100 lines that are left over. */
	private final int weight;

	Kind(int weight)
	{
		this.weight = weight;
	}

	/**
	 * The kinds a party has one of.
	 *
	 * @param named whether the player's name is known
	 * @param jokes whether there are jokes about the skill
	 */
	static List<Kind> musts(boolean named, boolean jokes)
	{
		final List<Kind> musts = new ArrayList<>(Arrays.asList(values()));
		if (!named)
		{
			musts.remove(NAME);
		}
		if (!jokes)
		{
			musts.remove(SKILL);
		}
		return musts;
	}

	/**
	 * The kinds of so many lines, the musts first.
	 *
	 * @param named whether the player's name may come once more; twice a party is enough
	 */
	static List<Kind> mix(int lines, List<Kind> musts, boolean named, Random random)
	{
		final List<Kind> kinds = new ArrayList<>(musts);
		while (kinds.size() < lines)
		{
			kinds.add(byWeight(named && !kinds.subList(musts.size(), kinds.size()).contains(NAME), random));
		}
		return new ArrayList<>(kinds.subList(0, lines));
	}

	private static Kind byWeight(boolean named, Random random)
	{
		int left = random.nextInt(named ? 100 : 100 - NAME.weight);
		for (final Kind kind : values())
		{
			if (kind == NAME && !named)
			{
				continue;
			}
			left -= kind.weight;
			if (left < 0)
			{
				return kind;
			}
		}
		return PLAIN;
	}
}

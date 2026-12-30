package com.levelupparty;

import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import javax.annotation.Nullable;
import net.runelite.api.Skill;

/** Which level gets a party, how big it is and whether it may start. */
final class PartyRules
{
	private static final int HUGE_LEVEL = 99;
	/** The first levels that can be gained: everybody begins at 1, and at 10 in Hitpoints. */
	private static final int FIRST_LEVEL = 2;
	private static final int FIRST_HITPOINTS_LEVEL = 11;
	private static final int LOWEST_PICK = 2;
	private static final int HIGHEST_PICK = 126;
	private static final int HUGE_TIMES = 3;
	private static final int HUGE_AT_LEAST = 12;

	private PartyRules()
	{
	}

	/**
	 * The party a level-up gets: the huge one when 99 was crossed and it is wanted, else one for the highest crossed
	 * level the player wants, else none.
	 */
	@Nullable
	static Celebration celebrate(LevelUp up, boolean hugeAt99, boolean everyLevel, Set<Integer> picked)
	{
		if (hugeAt99 && up.crossed(HUGE_LEVEL))
		{
			return new Celebration(up.skill, HUGE_LEVEL, true);
		}
		for (int level = up.to; level > up.from; level--)
		{
			if (everyLevel || picked.contains(level))
			{
				return new Celebration(up.skill, level, false);
			}
		}
		return null;
	}

	/** The levels the player listed: numbers 2 to 126 between commas or spaces; anything else is ignored. */
	static Set<Integer> pickedLevels(String text)
	{
		final Set<Integer> levels = new TreeSet<>();
		for (final String word : text.split("[,\\s]+"))
		{
			if (word.matches("\\d{1,3}"))
			{
				final int level = Integer.parseInt(word);
				if (level >= LOWEST_PICK && level <= HIGHEST_PICK)
				{
					levels.add(level);
				}
			}
		}
		return levels;
	}

	/** How many guests come, from the number the player set. */
	static int guests(int setting, boolean big)
	{
		return Math.min(PartyPlan.MAX_GUESTS, big ? Math.max(HUGE_AT_LEAST, HUGE_TIMES * setting) : setting);
	}

	/** The first thing that stands in the way of a level's party, or START. */
	static Verdict verdict(Place place, boolean duringFights)
	{
		if (!place.loggedIn)
		{
			return Verdict.LOGGED_OUT;
		}
		final Verdict wanted = wanted(place);
		if (!wanted.starts())
		{
			return wanted;
		}
		if (place.cutscene)
		{
			return Verdict.CUTSCENE;
		}
		if (place.fighting && !duringFights)
		{
			return Verdict.FIGHT;
		}
		return possible(place);
	}

	/** Where the player wants no level's party, or START: a party that is on ends there too. */
	static Verdict wanted(Place place)
	{
		if (place.paused)
		{
			return Verdict.PAUSED;
		}
		if (place.pvp)
		{
			return Verdict.PVP;
		}
		if (place.raid)
		{
			return Verdict.RAID;
		}
		return place.boss ? Verdict.BOSS : Verdict.START;
	}

	/** Where no party can be at all, or START: for whoever presses a button, nothing else counts. */
	static Verdict possible(Place place)
	{
		if (!place.loggedIn)
		{
			return Verdict.LOGGED_OUT;
		}
		if (place.onBoat)
		{
			return Verdict.BOAT;
		}
		return place.room ? Verdict.START : Verdict.NO_ROOM;
	}

	/** A level-up as it might happen, to try a party with: another skill and level each time, but no 99. */
	static Celebration example(Random random)
	{
		final Skill[] skills = Skill.values();
		final Skill skill = skills[random.nextInt(skills.length)];
		final int lowest = skill == Skill.HITPOINTS ? FIRST_HITPOINTS_LEVEL : FIRST_LEVEL;
		return new Celebration(skill, lowest + random.nextInt(HUGE_LEVEL - lowest), false);
	}
}

package com.levelupparty;

import java.util.EnumMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.runelite.api.Experience;
import net.runelite.api.Skill;

/** Notices level-ups from the XP alone. */
final class LevelWatcher
{
	private static final int MAX_LEVEL = 99;
	private static final int MAX_VIRTUAL_LEVEL = 126;

	private final Map<Skill, Integer> known = new EnumMap<>(Skill.class);
	private Skill lastGained = Skill.COOKING;

	/** Forgets the XP, so that the next report of each skill only stores it. The last gained skill stays. */
	void reset()
	{
		known.clear();
	}

	/**
	 * Takes a skill's XP and answers the level-up it made, or null. The first report of a skill after a reset only
	 * stores the XP.
	 *
	 * @param past99 whether levels above 99 count
	 */
	@Nullable
	LevelUp xpChanged(Skill skill, int xp, boolean past99)
	{
		final Integer before = known.put(skill, xp);
		if (before == null || xp <= before)
		{
			return null;
		}
		lastGained = skill;
		final int from = level(before, past99);
		final int to = level(xp, past99);
		return to > from ? new LevelUp(skill, from, to) : null;
	}

	/** The skill whose XP last went up, Cooking until one has. */
	Skill lastGained()
	{
		return lastGained;
	}

	/** The level this much XP is, capped at 99 unless levels past it count. */
	static int level(int xp, boolean past99)
	{
		return Math.min(Experience.getLevelForXp(xp), past99 ? MAX_VIRTUAL_LEVEL : MAX_LEVEL);
	}
}

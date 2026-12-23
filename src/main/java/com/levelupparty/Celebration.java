package com.levelupparty;

import net.runelite.api.Skill;

/** What one party is for. */
final class Celebration
{
	final Skill skill;
	final int level;
	/** The huge party at 99. */
	final boolean big;

	Celebration(Skill skill, int level, boolean big)
	{
		this.skill = skill;
		this.level = level;
		this.big = big;
	}
}

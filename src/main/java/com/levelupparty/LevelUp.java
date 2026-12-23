package com.levelupparty;

import net.runelite.api.Skill;

/** A level-up as it was noticed: the skill and every level crossed, {@code from + 1} to {@code to}. */
final class LevelUp
{
	final Skill skill;
	final int from;
	final int to;

	LevelUp(Skill skill, int from, int to)
	{
		this.skill = skill;
		this.from = from;
		this.to = to;
	}

	/** Whether this level-up went past or onto {@code level}. */
	boolean crossed(int level)
	{
		return level > from && level <= to;
	}
}

package com.levelupparty;

import javax.annotation.Nullable;

/** The one place where a level waits for its party. */
final class WaitingPlace
{
	/** How long a level waits, in game ticks: ten minutes. */
	static final int GIVE_UP_AFTER = 1000;

	private static final int HUGE_LEVEL = 99;

	@Nullable
	private Celebration what;
	private int since;

	/** The newest level takes the place, but nothing except another 99 replaces a waiting 99. */
	void offer(Celebration offered, int gameTick)
	{
		final Celebration there = waiting(gameTick);
		if (there != null && there.level == HUGE_LEVEL && offered.level != HUGE_LEVEL)
		{
			return;
		}
		what = offered;
		since = gameTick;
	}

	/** What is waiting, or null; a level that has waited too long is forgotten. */
	@Nullable
	Celebration waiting(int gameTick)
	{
		if (what != null && gameTick - since > GIVE_UP_AFTER)
		{
			what = null;
		}
		return what;
	}

	void clear()
	{
		what = null;
	}
}

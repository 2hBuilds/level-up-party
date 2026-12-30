package com.levelupparty;

import javax.annotation.Nullable;

/** The one place where a level waits for its party. */
final class WaitingPlace
{
	private static final int HUGE_LEVEL = 99;

	@Nullable
	private Celebration what;
	/** What waited at the last {@link #settle}. */
	@Nullable
	private Celebration settled;

	/** The newest level takes the place, but nothing except another 99 replaces a waiting 99. */
	void offer(Celebration offered)
	{
		if (what == null || what.level != HUGE_LEVEL || offered.level == HUGE_LEVEL)
		{
			what = offered;
		}
	}

	/** What is waiting, or null. */
	@Nullable
	Celebration waiting()
	{
		return what;
	}

	/** A game tick is over: what waits now can no longer be taken back. */
	void settle()
	{
		settled = what;
	}

	/** What was offered since the last {@link #settle} was no level of the player's: what waited before is back. */
	void takeBack()
	{
		what = settled;
	}

	void clear()
	{
		what = null;
		settled = null;
	}
}

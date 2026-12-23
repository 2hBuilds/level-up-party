package com.levelupparty;

import java.util.Arrays;

/** How long the last frames took, and whether the game has become much slower than it was. Client thread only. */
final class FrameClock
{
	/** So many of the last frames are kept. */
	private static final int KEPT = 32;
	/** Fewer frames than this say nothing. */
	private static final int FEWEST = 3;
	/** A typical frame no longer than this is never slow: half of 120 frames a second is still fast. */
	private static final long SLOW = 33_000_000L;

	private final long[] durations = new long[KEPT];
	private int count;
	private int next;
	/** When the last frame began; no frame has when {@link #begun} is false. */
	private long last;
	private boolean begun;
	/** The typical frame as it was, or 0 when that is not known. */
	private long before;

	/** A frame begins at this moment. */
	void frame(long nanos)
	{
		if (begun)
		{
			durations[next] = nanos - last;
			next = (next + 1) % KEPT;
			count = Math.min(KEPT, count + 1);
		}
		last = nanos;
		begun = true;
	}

	/** Keeps the typical frame of now as the one to compare with. */
	void remember()
	{
		before = count < FEWEST ? 0 : median();
	}

	/** The frames are counted from anew. */
	void mark()
	{
		count = 0;
		next = 0;
	}

	/**
	 * Whether a typical frame is now both slow and over 1.25 times what it was: some players cap their frame rate, so
	 * slow alone tells nothing. Frames that hardly come at all are slow too.
	 */
	boolean muchSlower()
	{
		if (before == 0)
		{
			return false;
		}
		if (count < FEWEST)
		{
			return true;
		}
		final long now = median();
		return now > SLOW && now * 4 > before * 5;
	}

	/** The middle one of the frames kept: one long hitch does not move it. */
	private long median()
	{
		final long[] sorted = Arrays.copyOf(durations, count);
		Arrays.sort(sorted);
		return sorted[count / 2];
	}
}

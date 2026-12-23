package com.levelupparty;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** {@link FrameClock}: whether the game has become much slower. */
public class FrameClockTest
{
	private final FrameClock clock = new FrameClock();
	private long now;

	@Test
	public void e4_muchSlower()
	{
		final int[][] cases = {{20, 20, 0}, {20, 40, 1}, {8, 16, 0}, {8, 34, 1}, {50, 52, 0}, {40, 53, 1}};
		for (final int[] c : cases)
		{
			final FrameClock each = new FrameClock();
			frames(each, 10, c[0]);
			each.remember();
			each.mark();
			frames(each, 10, c[1]);
			assertEquals(c[0] + " then " + c[1], c[2] == 1, each.muchSlower());
		}

		// one long hitch
		frames(clock, 10, 20);
		clock.remember();
		clock.mark();
		frames(clock, 5, 20);
		frames(clock, 1, 300);
		frames(clock, 5, 20);
		assertFalse(clock.muchSlower());

		// hardly a frame since the mark
		clock.mark();
		assertTrue(clock.muchSlower());
		frames(clock, 2, 20);
		assertTrue(clock.muchSlower());
		frames(clock, 1, 20);
		assertFalse(clock.muchSlower());

		// nothing known before
		final FrameClock fresh = new FrameClock();
		frames(fresh, 3, 20);
		fresh.remember();
		fresh.mark();
		assertFalse(fresh.muchSlower());
		frames(fresh, 10, 100);
		assertFalse(fresh.muchSlower());
	}

	private void frames(FrameClock to, int count, int millis)
	{
		for (int i = 0; i < count; i++)
		{
			now += millis * 1_000_000L;
			to.frame(now);
		}
	}
}

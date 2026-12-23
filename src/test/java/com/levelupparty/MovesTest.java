package com.levelupparty;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** {@link Moves}: the sums behind the moves. */
public class MovesTest
{
	private static int[] sixTimes(int[] part)
	{
		final int[] all = new int[part.length * 6];
		for (int i = 0; i < all.length; i++)
		{
			all[i] = part[i % part.length];
		}
		return all;
	}

	@Test
	public void t16_theFlashMobsFrames()
	{
		final int[] jig = sixTimes(new int[]{2, 2, 1, 1, 4, 2, 2, 2, 6, 2, 2, 2});
		final int[] spin = {4, 3, 2, 3, 8, 2, 1, 1, 1, 1, 1, 2, 2, 2, 3, 3, 4};
		final int[] jump = {4, 2, 2, 2, 6, 2, 6, 2, 6, 3, 3, 2, 4};
		final int[][] lengths = {jig, spin, spin, spin, jump, jump, jump};
		final int[] loop = Dance.FLASH_MOB.move(0).animations();
		assertEquals(lengths.length, loop.length);
		final int[][] expected = {
			{0, 2106, 0}, {167, 2106, 71}, {168, 2107, 0}, {210, 2107, 16}, {211, 2107, 0}, {296, 2107, 16},
			{297, 2109, 0}, {340, 2109, 12}, {341, 2109, 0}, {428, 2109, 12}, {429, 2106, 0},
		};
		for (final int[] at : expected)
		{
			final int shown = Moves.frameAt(lengths, at[0]);
			assertEquals("animation at " + at[0], at[1], loop[Moves.animationOf(shown)]);
			assertEquals("frame at " + at[0], at[2], Moves.frameOf(shown));
		}
	}

	@Test
	public void t18_theHopAndTheBob()
	{
		final int[][] hops = {{0, 0}, {6, 31}, {12, 45}, {13, 45}, {25, 0}};
		for (final int[] hop : hops)
		{
			assertEquals("hop at " + hop[0], hop[1], Moves.hop(hop[0]));
		}
		final int[][] bobs = {{0, 14}, {12, 28}, {25, 14}, {37, 0}};
		for (final int[] bob : bobs)
		{
			assertEquals("bob at " + bob[0], bob[1], Moves.bob(bob[0]));
		}
	}

	@Test
	public void t24_theGuestFacesThePlayer()
	{
		assertAngle(0, Moves.facing(0, Moves.TILE, 0, 0));
		assertAngle(512, Moves.facing(Moves.TILE, 0, 0, 0));
		assertAngle(1024, Moves.facing(0, -Moves.TILE, 0, 0));
		assertAngle(1536, Moves.facing(-Moves.TILE, 0, 0, 0));
	}

	private static void assertAngle(int expected, int actual)
	{
		final int off = Math.floorMod(actual - expected, 2048);
		assertTrue(expected + " but was " + actual, Math.min(off, 2048 - off) <= 1);
	}
}

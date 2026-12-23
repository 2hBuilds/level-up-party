package com.levelupparty;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import net.runelite.api.CollisionDataFlag;
import net.runelite.api.Perspective;
import net.runelite.api.Skill;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** {@link Spots}: where guests can stand. */
public class SpotsTest
{
	private static int ringOf(Spots.Tile tile)
	{
		return Math.max(Math.abs(tile.dx), Math.abs(tile.dy));
	}

	private static int inRing(List<Spots.Tile> seats, int ring)
	{
		int count = 0;
		for (final Spots.Tile seat : seats)
		{
			count += ringOf(seat) == ring ? 1 : 0;
		}
		return count;
	}

	@Test
	public void t19_theRingsOfAnOpenField()
	{
		final int[][] cases = {{8, 8, 0, 0}, {24, 8, 16, 0}, {48, 8, 16, 24}};
		for (final int[] c : cases)
		{
			final List<Spots.Tile> seats = Fixtures.open().seats(c[0], null);
			assertEquals(c[0], seats.size());
			assertEquals(c[0], new HashSet<>(seats).size());
			assertEquals(c[1], inRing(seats, 2));
			assertEquals(c[2], inRing(seats, 4));
			assertEquals(c[3], inRing(seats, 6));
			for (final Spots.Tile seat : seats)
			{
				assertTrue(seat.toString(), seat.dx % 2 == 0 && seat.dy % 2 == 0);
			}
		}
	}

	@Test
	public void t20_nobodyBehindAWall()
	{
		final int[][] flags = Fixtures.field();
		for (int x = 0; x < Fixtures.SIZE; x++)
		{
			flags[x][Fixtures.MIDDLE + 1] = CollisionDataFlag.BLOCK_MOVEMENT_FULL;
		}
		final List<Spots.Tile> seats = Spots.around(flags, Fixtures.MIDDLE, Fixtures.MIDDLE).seats(8, null);
		assertEquals(8, seats.size());
		assertEquals(5, inRing(seats, 2));
		assertEquals(3, inRing(seats, 4));
		for (final Spots.Tile seat : seats)
		{
			assertTrue(seat.toString(), seat.dy <= 0);
		}
	}

	@Test
	public void t21_aSmallRoom()
	{
		final Spots shut = walled(1);
		assertFalse(shut.any());
		assertEquals(0, shut.seats(8, null).size());
		final Place place = new Place();
		place.loggedIn = true;
		place.room = shut.any();
		assertEquals(Verdict.NO_ROOM, PartyRules.verdict(place, true));

		final Spots room = walled(2);
		assertTrue(room.any());
		final List<Spots.Tile> seats = room.seats(24, null);
		assertEquals(8, new HashSet<>(seats).size());
		assertEquals(8, inRing(seats, 1));
	}

	/** The player inside a square of walls {@code away} tiles off. */
	private static Spots walled(int away)
	{
		final int[][] flags = Fixtures.field();
		for (int dx = -away; dx <= away; dx++)
		{
			for (int dy = -away; dy <= away; dy++)
			{
				if (Math.max(Math.abs(dx), Math.abs(dy)) == away)
				{
					flags[Fixtures.MIDDLE + dx][Fixtures.MIDDLE + dy] = CollisionDataFlag.BLOCK_MOVEMENT_FULL;
				}
			}
		}
		return Spots.around(flags, Fixtures.MIDDLE, Fixtures.MIDDLE);
	}

	@Test
	public void t22_theEdgeOfTheScene()
	{
		for (final int at : new int[]{0, Fixtures.SIZE - 1})
		{
			final List<Spots.Tile> seats = Spots.around(Fixtures.field(), at, at).seats(100, null);
			assertFalse(seats.isEmpty());
			for (final Spots.Tile seat : seats)
			{
				assertTrue(seat.toString(), at + seat.dx >= 0 && at + seat.dx < Fixtures.SIZE);
				assertTrue(seat.toString(), at + seat.dy >= 0 && at + seat.dy < Fixtures.SIZE);
			}
		}
		assertFalse(Spots.around(null, 0, 0).any());
		assertFalse(Spots.around(Fixtures.field(), -1, 0).any());
	}

	/** The camera's angles were once told in 2048ths of a turn, as a model's facing still is. */
	@Test
	public void b10_theCamerasUnitIsTheOneRuneLiteProjectsWith()
	{
		assertEquals(Perspective.SINE14.length, Spots.CAMERA_TURN);
		assertEquals("a model's facing", Perspective.SINE.length, 2 * Moves.facing(0, -1, 0, 0));
	}

	@Test
	public void t23_theSpecialGuestStandsBehind()
	{
		// the camera looks north, east, south, west
		final int[][] cases = {{0, 0, 4}, {12288, 4, 0}, {8192, 0, -4}, {4096, -4, 0}};
		for (final int[] c : cases)
		{
			final Spots.Tile stage = Fixtures.open().farthest(c[0]);
			assertEquals("yaw " + c[0], new Spots.Tile(c[1], c[2]), stage);
			final List<Role> roles = PartyPlan.roles(new Celebration(Skill.FISHING, 99, true), Theme.ANIMAL_FARM,
				Dance.JIG, 24, Fixtures.open(), c[0], new Random(c[0]), Fixtures.WEIGHTS);
			final Role special = roles.get(roles.size() - 1);
			assertEquals(c[1] * Moves.TILE, special.east);
			assertEquals(c[2] * Moves.TILE, special.north);
			for (final Spots.Tile seat : Fixtures.open().seats(23, stage))
			{
				assertTrue(seat.toString(), Math.max(Math.abs(seat.dx - c[1]), Math.abs(seat.dy - c[2])) >= 2);
			}
		}
	}
}

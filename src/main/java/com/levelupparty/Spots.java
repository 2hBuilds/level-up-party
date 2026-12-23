package com.levelupparty;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import javax.annotation.Nullable;
import net.runelite.api.CollisionDataFlag;

/** The tiles round the player that a guest can reach, and where each guest stands. */
final class Spots
{
	/** How far from the player's tile the flood goes, each way. */
	static final int REACH = 6;
	private static final int SIDE = 2 * REACH + 1;
	/** The ring the special guest stands on. */
	private static final int STAGE_RING = 4;
	private static final double SAME = 0.000001;
	/** The camera's units in one full turn, eight times as fine as those a model's facing is told in. */
	static final int CAMERA_TURN = 16384;
	/** East, north and the flag that closes that side of the tile being left. */
	private static final int[][] STEPS = {
		{0, 1, CollisionDataFlag.BLOCK_MOVEMENT_NORTH},
		{1, 0, CollisionDataFlag.BLOCK_MOVEMENT_EAST},
		{0, -1, CollisionDataFlag.BLOCK_MOVEMENT_SOUTH},
		{-1, 0, CollisionDataFlag.BLOCK_MOVEMENT_WEST},
	};

	/** Every reached tile but the player's own. */
	private final List<Tile> reached;

	private Spots(List<Tile> reached)
	{
		this.reached = reached;
	}

	/**
	 * Floods out from the player's tile, north, south, east and west only.
	 *
	 * @param flags the plane's collision flags, {@code flags[x][y]}, x east and y north; null reaches nothing
	 */
	static Spots around(int[][] flags, int sceneX, int sceneY)
	{
		final List<Tile> found = new ArrayList<>();
		if (flags == null || !inside(flags, sceneX, sceneY))
		{
			return new Spots(found);
		}
		final boolean[][] seen = new boolean[SIDE][SIDE];
		seen[REACH][REACH] = true;
		final Deque<Tile> open = new ArrayDeque<>();
		open.add(new Tile(0, 0));
		while (!open.isEmpty())
		{
			final Tile from = open.remove();
			for (final int[] step : STEPS)
			{
				final int dx = from.dx + step[0];
				final int dy = from.dy + step[1];
				if (Math.abs(dx) > REACH || Math.abs(dy) > REACH || seen[dx + REACH][dy + REACH]
					|| !inside(flags, sceneX + dx, sceneY + dy)
					|| (flags[sceneX + from.dx][sceneY + from.dy] & step[2]) != 0
					|| (flags[sceneX + dx][sceneY + dy] & CollisionDataFlag.BLOCK_MOVEMENT_FULL) != 0)
				{
					continue;
				}
				seen[dx + REACH][dy + REACH] = true;
				final Tile tile = new Tile(dx, dy);
				found.add(tile);
				open.add(tile);
			}
		}
		return new Spots(found);
	}

	private static boolean inside(int[][] flags, int x, int y)
	{
		return x >= 0 && x < flags.length && y >= 0 && y < flags[x].length;
	}

	/** Whether there is a tile for anybody at all. */
	boolean any()
	{
		return !reached.isEmpty();
	}

	/**
	 * Where up to {@code count} guests stand, in the order they are filled: every second tile in rings 2, 4 and 6,
	 * clockwise from north and spread out, then the other reached tiles, nearest first.
	 *
	 * @param keepAwayFrom a tile nobody may stand nearer than 2 to, or null
	 */
	List<Tile> seats(int count, @Nullable Tile keepAwayFrom)
	{
		final List<Tile> seats = new ArrayList<>();
		for (int ring = 2; ring <= REACH; ring += 2)
		{
			final List<Tile> tiles = ring(ring, keepAwayFrom);
			final int left = Math.max(0, count - seats.size());
			if (left < tiles.size())
			{
				for (int i = 0; i < left; i++)
				{
					seats.add(tiles.get(i * tiles.size() / left));
				}
			}
			else
			{
				seats.addAll(tiles);
			}
		}
		final List<Tile> others = new ArrayList<>();
		for (final Tile tile : reached)
		{
			if (!tile.even() && !tile.near(keepAwayFrom))
			{
				others.add(tile);
			}
		}
		others.sort(Comparator.<Tile>comparingInt(t -> t.dx * t.dx + t.dy * t.dy)
			.thenComparingDouble(Tile::clockwise));
		for (int i = 0; i < others.size() && seats.size() < count; i++)
		{
			seats.add(others.get(i));
		}
		return seats;
	}

	/** The even tiles of one ring, clockwise from north. */
	private List<Tile> ring(int ring, @Nullable Tile keepAwayFrom)
	{
		final List<Tile> tiles = new ArrayList<>();
		for (final Tile tile : reached)
		{
			if (tile.even() && Math.max(Math.abs(tile.dx), Math.abs(tile.dy)) == ring && !tile.near(keepAwayFrom))
			{
				tiles.add(tile);
			}
		}
		tiles.sort(Comparator.comparingDouble(Tile::clockwise));
		return tiles;
	}

	/**
	 * The ring 4 tile deepest along the way the camera looks, so that whoever stands there hides nobody; of equals, the
	 * one nearest the middle of the view. Null when no ring 4 tile is reached.
	 */
	@Nullable
	Tile farthest(int cameraYaw)
	{
		final double angle = cameraYaw * 2 * Math.PI / CAMERA_TURN;
		final double east = -Math.sin(angle);
		final double north = Math.cos(angle);
		Tile best = null;
		double bestDepth = 0;
		double bestAside = 0;
		// Clockwise from north, so the first of two equals stays.
		for (final Tile tile : ring(STAGE_RING, null))
		{
			final double depth = tile.dx * east + tile.dy * north;
			final double aside = Math.abs(tile.dx * north - tile.dy * east);
			final boolean asDeep = depth > bestDepth - SAME;
			if (best == null || depth > bestDepth + SAME || asDeep && aside < bestAside - SAME)
			{
				best = tile;
				bestDepth = depth;
				bestAside = aside;
			}
		}
		return best;
	}

	/** A tile, counted from the player's: {@code dx} tiles east and {@code dy} north. */
	static final class Tile
	{
		final int dx;
		final int dy;

		Tile(int dx, int dy)
		{
			this.dx = dx;
			this.dy = dy;
		}

		private boolean even()
		{
			return dx % 2 == 0 && dy % 2 == 0;
		}

		private boolean near(@Nullable Tile other)
		{
			return other != null && Math.max(Math.abs(dx - other.dx), Math.abs(dy - other.dy)) < 2;
		}

		/** The angle from north going clockwise, from 0 up to a full turn. */
		private double clockwise()
		{
			final double angle = Math.atan2(dx, dy);
			return angle < 0 ? angle + 2 * Math.PI : angle;
		}

		@Override
		public boolean equals(Object other)
		{
			return other instanceof Tile && ((Tile) other).dx == dx && ((Tile) other).dy == dy;
		}

		@Override
		public int hashCode()
		{
			return 31 * dx + dy;
		}

		@Override
		public String toString()
		{
			return "(" + dx + "," + dy + ")";
		}
	}
}

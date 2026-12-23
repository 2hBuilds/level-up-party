package com.levelupparty;

/**
 * The sums behind every move, with nothing from the client in them. A tick is a client tick, 20 ms; 128 units are one
 * tile; an angle runs from 0 to 2047 (0 south, 512 west, 1024 north, 1536 east).
 */
final class Moves
{
	/** One tile, in the scene's units. */
	static final int TILE = 128;

	private static final int FULL_TURN = 2048;
	/** Angle units in one radian. */
	private static final double UNITS_PER_RADIAN = 325.949;
	private static final int HOP_HEIGHT = 45;
	private static final int BOB_HEIGHT = 14;
	/** One full wave of the hop (two hops) and of the bob, in ticks. */
	private static final int WAVE_TICKS = 50;
	/** One full turn of the spin, in ticks. */
	private static final int SPIN_TICKS = 100;

	private Moves()
	{
	}

	/** How many ticks these animations take, one after another; one row of frame lengths for each animation. */
	static int length(int[][] frameLengths)
	{
		int total = 0;
		for (final int[] animation : frameLengths)
		{
			total += length(animation);
		}
		return total;
	}

	/** How many ticks one animation takes. */
	static int length(int[] frameLengths)
	{
		int total = 0;
		for (final int ticks : frameLengths)
		{
			total += ticks;
		}
		return total;
	}

	/**
	 * What a loop of animations shows {@code ticks} after it began: the animation's place in the loop in the upper 16
	 * bits ({@link #animationOf}) and its frame in the lower 16 ({@link #frameOf}). One number, so that nothing is
	 * created for each guest on each tick.
	 */
	static int frameAt(int[][] frameLengths, int ticks)
	{
		final int total = length(frameLengths);
		if (total <= 0)
		{
			return 0;
		}
		int left = Math.floorMod(ticks, total);
		for (int animation = 0; animation < frameLengths.length; animation++)
		{
			final int[] lengths = frameLengths[animation];
			for (int frame = 0; frame < lengths.length; frame++)
			{
				if (left < lengths[frame])
				{
					return (animation << 16) | frame;
				}
				left -= lengths[frame];
			}
		}
		return 0;
	}

	/** The animation's place in the loop, from {@link #frameAt}. */
	static int animationOf(int at)
	{
		return at >>> 16;
	}

	/** The frame, from {@link #frameAt}. */
	static int frameOf(int at)
	{
		return at & 0xFFFF;
	}

	/** The frame of an animation that plays once and then stays on its last frame. */
	static int heldFrame(int[] frameLengths, int ticks)
	{
		int left = ticks;
		for (int frame = 0; frame < frameLengths.length; frame++)
		{
			if (left < frameLengths[frame])
			{
				return frame;
			}
			left -= frameLengths[frame];
		}
		return Math.max(0, frameLengths.length - 1);
	}

	/** How far off the ground a guest is, {@code ticks} into its move. */
	static int lift(Move.Extra extra, int ticks)
	{
		switch (extra)
		{
			case HOP:
			case HOP_AND_SPIN:
				return hop(ticks);
			case BOB:
				return bob(ticks);
			default:
				return 0;
		}
	}

	/** How far a guest has turned away from facing the player, {@code ticks} into its move. */
	static int turn(Move.Extra extra, int ticks)
	{
		return extra == Move.Extra.HOP_AND_SPIN ? spin(ticks) : 0;
	}

	static int hop(int ticks)
	{
		return (int) Math.round(HOP_HEIGHT * Math.abs(wave(ticks)));
	}

	static int bob(int ticks)
	{
		return (int) Math.round(BOB_HEIGHT * (1 + wave(ticks)));
	}

	static int spin(int ticks)
	{
		return Math.floorMod(ticks, SPIN_TICKS) * FULL_TURN / SPIN_TICKS;
	}

	private static double wave(int ticks)
	{
		return Math.sin(2 * Math.PI * ticks / WAVE_TICKS);
	}

	/** The angle at which a guest looks at the player. */
	static int facing(int guestX, int guestY, int playerX, int playerY)
	{
		return (int) Math.round(Math.atan2(guestX - playerX, guestY - playerY) * UNITS_PER_RADIAN) & (FULL_TURN - 1);
	}
}

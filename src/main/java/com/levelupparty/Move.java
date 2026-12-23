package com.levelupparty;

/**
 * What a guest does for as long as it stays: the game's own animations, one after another and round again, and what
 * the code adds on top. An animation fits only an NPC on its own skeleton; the cast test checks every pair.
 */
final class Move
{
	/** What the code adds to the animation. */
	enum Extra
	{
		NONE,
		/** Up and down, for an animal with no dance of its own. */
		HOP,
		/** The hop with a slow turn. */
		HOP_AND_SPIN,
		/** A gentle rise and fall, for the big ones and the ghost. */
		BOB
	}

	private final Extra extra;
	private final int[] animations;

	private Move(Extra extra, int[] animations)
	{
		this.extra = extra;
		this.animations = animations;
	}

	/** These animations in this order; most moves have one. */
	static Move of(int... animations)
	{
		return new Move(Extra.NONE, animations.clone());
	}

	/** The same animations with something added in code. */
	Move with(Extra added)
	{
		return new Move(added, animations);
	}

	int[] animations()
	{
		return animations.clone();
	}

	Extra extra()
	{
		return extra;
	}
}

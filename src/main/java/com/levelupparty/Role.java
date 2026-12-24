package com.levelupparty;

import javax.annotation.Nullable;

/**
 * One guest's part in one party: who it is, when it comes, where it stands and what it does. {@link PartyPlan} makes
 * them, {@link PartyStage} plays them. Every tick counts from the party's start.
 */
final class Role
{
	/**
	 * A guest is seen this many ticks after its puff of smoke began, and gone this many after its last puff began: the
	 * cloud is at its widest then, and hides more of a guest than at any other moment.
	 */
	static final int SEEN_AFTER = 31;
	/**
	 * The tick at which the plugin looks whether the game still runs well. The first wave has come by then; everybody
	 * else comes after it, or not at all.
	 */
	static final int LOOK = 85;
	/** At a 99 every cape emote starts at this tick, all together; until then those guests stand. */
	static final int CAPES_START = 40;

	final Guest guest;
	/** Its place in line: 0, 1, 2 ... */
	final int number;
	/** The tick its first puff of smoke begins. */
	final int arrives;
	/** What it does; at a 99 a guest with a cape emote stands until {@link #CAPES_START} and never does this. */
	final Move move;
	/** How many ticks into its move it is when the party starts. */
	final int offset;
	/** The skill cape emote it does, or null. */
	@Nullable
	final CapeEmote cape;
	/** Whether the emote has its effect: the fishing docks, the anvil. */
	final boolean effect;
	/** Where it stands, from the middle of the player's tile, in units of which 128 are a tile: east and north. */
	final int east;
	final int north;
	/** Whether it is one of the crowd of a huge party, which jumps and shouts together; see {@link Frenzy}. */
	final boolean jumps;

	Role(Guest guest, int number, int arrives, Move move, int offset, @Nullable CapeEmote cape, boolean effect,
		int east, int north, boolean jumps)
	{
		this.guest = guest;
		this.number = number;
		this.arrives = arrives;
		this.move = move;
		this.offset = offset;
		this.cape = cape;
		this.effect = effect;
		this.east = east;
		this.north = north;
		this.jumps = jumps;
	}

	/** Whether this guest has come before the plugin looks. */
	boolean firstWave()
	{
		return arrives <= LOOK;
	}
}

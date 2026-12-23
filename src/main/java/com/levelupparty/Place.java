package com.levelupparty;

/** What was read about where the player is; the client's half fills it in. */
final class Place
{
	boolean loggedIn;
	/** A world where levels are not real. */
	boolean fakeLevels;
	/** The Wilderness or a PvP area. */
	boolean pvp;
	boolean onBoat;
	boolean fighting;
	boolean instanced;
	/** There is a free tile for a guest. */
	boolean room;
}

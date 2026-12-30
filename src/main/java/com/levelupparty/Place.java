package com.levelupparty;

/** What was read about where the player is; the client's half fills it in. */
final class Place
{
	boolean loggedIn;
	/** "Pause until logout" is on. */
	boolean paused;
	/** In a PvP area, a raid or a boss fight, and the player wants no party there. */
	boolean pvp;
	boolean raid;
	boolean boss;
	boolean cutscene;
	boolean onBoat;
	boolean fighting;
	/** There is a free tile for a guest. */
	boolean room;
}

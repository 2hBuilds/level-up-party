package com.levelupparty;

/** Whether a party may start, and if not, why. The order is the order they are looked at. */
enum Verdict
{
	LOGGED_OUT("Log in to start."),
	PAUSED("Paused until you log out."),
	PVP("The party starts in a safe area."),
	RAID("The party starts when you leave here."),
	BOSS("The party starts after the boss fight."),
	CUTSCENE("The party starts after the cutscene."),
	FIGHT("The party starts after the fight."),
	BOAT("The party starts on land."),
	NO_ROOM("The party starts when there is room."),
	START("Your next level throws a party.");

	/** The sidebar's line instead of START's while only the levels the player picked get a party. */
	static final String PICKED_LEVELS = "Your next picked level throws a party.";
	/** The sidebar's line while a party is on. */
	static final String PARTY_ON = "Party on!";

	private final String words;

	Verdict(String words)
	{
		this.words = words;
	}

	/** The sidebar's line. */
	String words()
	{
		return words;
	}

	boolean starts()
	{
		return this == START;
	}
}

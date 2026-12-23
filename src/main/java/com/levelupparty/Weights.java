package com.levelupparty;

/** How heavy something of a party is to draw, in triangles: that, not the number of guests, is what slows the game. */
interface Weights
{
	int of(Guest guest);

	/** The effect of one cape emote; the guest who does it is weighed for itself. */
	int of(CapeEmote cape);
}

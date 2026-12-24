package com.levelupparty;

import java.awt.Color;

/**
 * The game's own effects for the text over a head, letter by letter. {@code c} is the ticks since the line began
 * (0 to 149), {@code letter} the letter's place in the line. The rainbow is our own version, and so are the
 * ones from {@link #GOLD} on: the looks of the big words of a 99, which {@link BigText} draws.
 */
enum TextFx
{
	YELLOW, GLOW1, GLOW3, FLASH1, WAVE, WAVE2, RAINBOW,
	GOLD, FIRE, ICE, RUBY, EMERALD, SPECTRUM, DRAGONSTONE, PINK;

	private static final int PLAIN = 0xFFFF00;
	/** Who gets what: the party's first line glows, the second is plain, and round again after the eighth. */
	private static final TextFx[] IN_TURN = {GLOW1, YELLOW, WAVE, GLOW3, WAVE2, FLASH1, RAINBOW, YELLOW};

	/** The effect of a party's line number {@code number} (0, 1, 2 ...). */
	static TextFx ofLine(int number)
	{
		return IN_TURN[number % IN_TURN.length];
	}

	/** The look of a 99's big shout number {@code number}: everybody has another one, and gold comes first. */
	static TextFx ofShout(int number)
	{
		return values()[GOLD.ordinal() + number % (values().length - GOLD.ordinal())];
	}

	/** Whether it is a look of the big words, which {@link BigText} draws. */
	boolean big()
	{
		return compareTo(GOLD) >= 0;
	}

	/** The colour of one letter, 0xRRGGBB. */
	int colour(int since, int letter, int letters)
	{
		// a line that stays longer glows from the start again
		final int c = since % SpokenLine.TICKS;
		switch (this)
		{
			case GLOW1:
				return c < 50 ? 0xFF0000 + c * 0x500
					: c < 100 ? 0xFFFF00 - (c - 50) * 0x50000 : 0x00FF00 + (c - 100) * 5;
			case GLOW3:
				return c < 50 ? 0xFFFFFF - c * 0x50005
					: c < 100 ? 0x00FF00 + (c - 50) * 0x50005 : 0xFFFFFF - (c - 100) * 0x50000;
			case FLASH1:
				return c % 20 < 10 ? 0xFF0000 : PLAIN;
			case RAINBOW:
				return Color.HSBtoRGB((float) letter / Math.max(1, letters), 1f, 1f) & 0xFFFFFF;
			default:
				return PLAIN;
		}
	}

	/** Whether every letter has a colour or a place of its own; else a line can be drawn in one go. */
	boolean byLetter()
	{
		return this == RAINBOW || this == WAVE || this == WAVE2;
	}

	/** How far right a letter is moved, in px. */
	int shiftX(int c, int letter)
	{
		return this == WAVE2 ? sway(letter / 5.0, c) : 0;
	}

	/** How far down a letter is moved, in px. */
	int shiftY(int c, int letter)
	{
		return this == WAVE ? sway(letter / 2.0, c) : this == WAVE2 ? sway(letter / 3.0, c) : 0;
	}

	/** Whole px, cut and not rounded, as the game does it. */
	private static int sway(double along, int c)
	{
		return (int) (Math.sin(along + c / 5.0) * 5);
	}
}

package com.levelupparty;

import java.util.Random;

/**
 * A word drawn out the way people really type it, another length each time: "M<o>!" becomes "Moooooooo!". What stands
 * between the brackets is said again and again.
 */
final class Cry
{
	private static final int FEWEST = 3;
	/** The most letters one cry adds, all its brackets together. */
	static final int MOST = 30;

	private Cry()
	{
	}

	static String out(String cry, int letters, Random random)
	{
		final String[] parts = cry.split("[<>]", -1);
		final int brackets = parts.length / 2;
		final StringBuilder out = new StringBuilder(parts[0]);
		for (int i = 1; i < parts.length; i += 2)
		{
			final int most = letters / brackets / parts[i].length();
			out.append(parts[i].repeat(FEWEST + random.nextInt(most - FEWEST + 1))).append(parts[i + 1]);
		}
		return out.toString();
	}
}

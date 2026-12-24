package com.levelupparty;

import java.util.Random;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

/** "Surprise me" for the theme, and "Random" for the dance. */
public class SurpriseTest
{
	@Test
	public void t11_neverTheSameTwiceRunning()
	{
		for (int seed = 0; seed < 200; seed++)
		{
			final Random random = new Random(seed);
			final Theme theme = Theme.pick(Theme.SURPRISE_ME, null, random);
			final Theme nextTheme = Theme.pick(Theme.SURPRISE_ME, theme, random);
			assertNotEquals(Theme.SURPRISE_ME, theme);
			assertNotEquals(Theme.SURPRISE_ME, nextTheme);
			assertNotEquals(theme, nextTheme);
			final Dance dance = Dance.pick(Dance.SURPRISE_ME, null, random);
			final Dance nextDance = Dance.pick(Dance.SURPRISE_ME, dance, random);
			assertNotEquals(Dance.SURPRISE_ME, dance);
			assertNotEquals(Dance.SURPRISE_ME, nextDance);
			assertNotEquals(dance, nextDance);
		}
		assertEquals("two words for two things", "Surprise me", Theme.SURPRISE_ME.toString());
		assertEquals("Random", Dance.SURPRISE_ME.toString());
		assertEquals(Theme.GOBLIN_MOB, Theme.pick(Theme.GOBLIN_MOB, Theme.GOBLIN_MOB, new Random(1)));
		assertEquals(Dance.JIG, Dance.pick(Dance.JIG, Dance.JIG, new Random(1)));
	}
}

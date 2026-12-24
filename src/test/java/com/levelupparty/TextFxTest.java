package com.levelupparty;

import java.util.List;
import java.util.Random;
import net.runelite.api.Skill;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

/** {@link TextFx}: the effects of the text over a head. */
public class TextFxTest
{
	@Test
	public void t27_theGlows()
	{
		final int[] at = {0, 49, 50, 99, 100, 149};
		final int[] glow1 = {0xFF0000, 0xFFF500, 0xFFFF00, 0x0AFF00, 0x00FF00, 0x00FFF5};
		final int[] glow3 = {0xFFFFFF, 0x0AFF0A, 0x00FF00, 0xF5FFF5, 0xFFFFFF, 0x0AFFFF};
		for (int i = 0; i < at.length; i++)
		{
			assertEquals("glow1 at " + at[i], glow1[i], TextFx.GLOW1.colour(at[i], 0, 5));
			assertEquals("glow3 at " + at[i], glow3[i], TextFx.GLOW3.colour(at[i], 0, 5));
		}
	}

	@Test
	public void t28_plainYellowWhenTheEffectsAreOff()
	{
		final Random random = new Random(1);
		final Celebration what = new Celebration(Skill.FISHING, 50, false);
		final List<Role> roles = PartyPlan.roles(what, Theme.GOBLIN_MOB, Dance.JIG, 30, Fixtures.open(), 0, random,
			Fixtures.WEIGHTS);
		final List<SpokenLine> script = Speech.script(roles, Theme.GOBLIN_MOB, what, null, 1500, false, new Heard(), random);
		assertFalse(script.isEmpty());
		for (final SpokenLine line : script)
		{
			assertEquals(TextFx.YELLOW, line.fx);
			final int letters = line.text.length();
			for (int c = 0; c < SpokenLine.TICKS; c++)
			{
				for (int letter = 0; letter < letters; letter++)
				{
					assertEquals(0xFFFF00, line.fx.colour(c, letter, letters));
					assertEquals(0, line.fx.shiftX(c, letter));
					assertEquals(0, line.fx.shiftY(c, letter));
				}
			}
		}
	}
}

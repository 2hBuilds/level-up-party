package com.levelupparty;

import java.io.IOException;
import java.util.Map;
import net.runelite.api.Skill;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

/** {@link CapeEmote}, against the ids read from the game's cache. */
public class CapeEmoteTest
{
	@Test
	public void t15_theCapeTable() throws IOException
	{
		final Map<Integer, String[]> capes = Fixtures.ids("cape");
		final Map<Integer, String[]> animations = Fixtures.ids("animation");
		assertEquals(24, Skill.values().length);
		assertEquals(24, CapeEmote.values().length);
		assertEquals(24, capes.size());
		for (final Skill skill : Skill.values())
		{
			final CapeEmote cape = CapeEmote.of(skill);
			assertNotNull(skill.getName(), cape);
			final String[] row = capes.get(cape.emote());
			assertNotNull(skill.getName(), row);
			assertEquals(skill.getName(), row[2]);
			assertEquals(skill.getName(), row[3], Integer.toString(cape.effectModel()));
			assertEquals(skill.getName(), row[4], Integer.toString(cape.effectAnimation()));
			final String[] emote = animations.get(cape.emote());
			assertEquals(skill.getName(), "0", emote[3]);
			assertEquals(skill.getName(), emote[5], row[5]);
		}
	}
}

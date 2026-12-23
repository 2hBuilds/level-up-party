package com.levelupparty;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.runelite.api.Skill;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

/** Everybody in {@link Theme}, against the ids read from the game's cache. */
public class CastTest
{
	@Test
	public void t12_everyMoveFitsItsGuest() throws IOException
	{
		final Map<Integer, String[]> npcs = Fixtures.ids("npc");
		final Map<Integer, String[]> animations = Fixtures.ids("animation");
		final List<Guest> everybody = new ArrayList<>(Theme.CAPE_DANCERS);
		for (final Theme theme : Theme.values())
		{
			everybody.addAll(theme.cast());
			if (theme.special() != null)
			{
				everybody.add(theme.special());
			}
		}
		for (final Guest guest : everybody)
		{
			final String[] npc = npcs.get(guest.npc());
			assertNotNull(guest + " " + guest.npc(), npc);
			assertEquals(guest.toString(), npc[4], Integer.toString(guest.stand()));
			final List<Integer> does = new ArrayList<>();
			does.add(guest.stand());
			if (guest.move() != null)
			{
				add(does, guest.move());
			}
			else
			{
				// A human does whatever the dance or the cape says.
				for (final Dance dance : Dance.values())
				{
					for (int number = 0; dance != Dance.SURPRISE_ME && number < 10; number++)
					{
						add(does, dance.move(number));
					}
				}
				for (final Skill skill : Skill.values())
				{
					does.add(CapeEmote.of(skill).emote());
				}
			}
			for (final int animation : does)
			{
				final String[] row = animations.get(animation);
				assertNotNull(guest + " " + animation, row);
				assertEquals(guest + " " + animation, npc[3], row[3]);
			}
		}
	}

	private static void add(List<Integer> does, Move move)
	{
		for (final int animation : move.animations())
		{
			does.add(animation);
		}
	}
}

package com.levelupparty;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import net.runelite.api.Skill;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/** {@link PartyPlan}: who comes and where. */
public class PartyPlanTest
{
	private static final Theme[] THEMES = {
		Theme.HUMAN_PARTY, Theme.DRUNKEN_DWARVES, Theme.ANIMAL_FARM, Theme.PENGUIN_BAND, Theme.GRAVEYARD_BASH,
		Theme.GOBLIN_MOB,
	};

	private static List<Role> plan(Theme theme, Dance dance, int wanted, boolean big, int seed)
	{
		return PartyPlan.roles(new Celebration(Skill.FISHING, big ? 99 : 50, big), theme, dance, wanted,
			Fixtures.open(), 0, new Random(seed), Fixtures.WEIGHTS);
	}

	@Test
	public void t13_thePlanOfAnOrdinaryParty()
	{
		for (int seed = 0; seed < 50; seed++)
		{
			for (final Theme theme : THEMES)
			{
				checkRounds(theme, plan(theme, Dance.JIG, 8, false, seed), 8);
			}
			checkRounds(Theme.PENGUIN_BAND, plan(Theme.PENGUIN_BAND, Dance.JIG, 30, false, seed), 30);
			checkGenerals(plan(Theme.GOBLIN_MOB, Dance.JIG, 8, false, seed));
		}
	}

	private static void checkRounds(Theme theme, List<Role> roles, int wanted)
	{
		assertEquals(theme.toString(), wanted, roles.size());
		final List<Guest> cast = theme.cast();
		final List<Guest> guests = new ArrayList<>();
		for (int i = 0; i < roles.size(); i++)
		{
			final Role role = roles.get(i);
			assertEquals(i, role.number);
			assertEquals("in two waves", i < 8 ? i * 4 : 86 + (i - 8) * 2, role.arrives);
			assertNull(role.cape);
			guests.add(role.guest);
		}
		for (final Guest guest : cast)
		{
			if (guest.isFirst())
			{
				assertTrue(theme + " " + guest, guests.contains(guest));
			}
		}
		for (int from = 0; from < guests.size(); from += cast.size())
		{
			final List<Guest> round = guests.subList(from, Math.min(guests.size(), from + cast.size()));
			assertEquals(theme + " twice in a round", round.size(), new HashSet<>(round).size());
			assertTrue(cast.containsAll(round));
		}
	}

	private static void checkGenerals(List<Role> roles)
	{
		final Role red = of(roles, Theme.GOBLIN_MOB.cast().get(0));
		final Role green = of(roles, Theme.GOBLIN_MOB.cast().get(1));
		assertTrue("the generals are on opposite sides", red.east * green.east + red.north * green.north < 0);
	}

	private static Role of(List<Role> roles, Guest guest)
	{
		for (final Role role : roles)
		{
			if (role.guest == guest)
			{
				return role;
			}
		}
		throw new AssertionError(guest + " did not come");
	}

	@Test
	public void t14_thePlanOfAHugeParty()
	{
		assertEquals(30, PartyPlan.MAX_GUESTS);
		assertEquals(24, PartyRules.guests(8, true));
		assertEquals("never more than 30", 30, PartyRules.guests(20, true));
		assertEquals(18, PartyRules.guests(6, true));
		assertEquals("never fewer than 12", 12, PartyRules.guests(1, true));
		for (int seed = 0; seed < 50; seed++)
		{
			for (final Theme theme : THEMES)
			{
				final List<Role> roles = plan(theme, Dance.JIG, 24, true, seed);
				assertEquals(theme.toString(), 24, roles.size());
				final Set<String> tiles = new HashSet<>();
				for (int i = 0; i < roles.size(); i++)
				{
					final Role role = roles.get(i);
					assertEquals(i, role.number);
					final int due = theme != Theme.HUMAN_PARTY && i == 23 ? 16 : i < 8 ? i * 2 : 86 + (i - 8) * 2;
					assertEquals(theme + " " + i, due, role.arrives);
					assertTrue("one to a tile", tiles.add(role.east + "," + role.north));
					if (i < 8)
					{
						assertSame(Theme.CAPE_DANCERS.get(i), role.guest);
					}
					if (i < 8 || theme == Theme.HUMAN_PARTY)
					{
						assertNotNull(role.cape);
						assertEquals(CapeEmote.FISHING, role.cape);
						assertEquals(CapeEmote.FISHING.emote(), role.move.animations()[0]);
						assertEquals(0, role.offset);
					}
					else
					{
						assertNull(role.cape);
					}
				}
				if (theme == Theme.HUMAN_PARTY)
				{
					for (final Role role : roles)
					{
						assertTrue(theme.cast().contains(role.guest));
					}
					continue;
				}
				final Role special = roles.get(23);
				assertSame(theme.special(), special.guest);
				for (final Role role : roles.subList(0, 23))
				{
					assertTrue(Math.max(Math.abs(role.east - special.east), Math.abs(role.north - special.north))
						>= 2 * Moves.TILE);
				}
				for (final Role role : roles.subList(8, 23))
				{
					assertTrue(theme.cast().contains(role.guest));
				}
				if (theme == Theme.GOBLIN_MOB)
				{
					checkGenerals(roles);
				}
			}
		}
	}

	@Test
	public void e1_twoWaves()
	{
		for (int seed = 0; seed < 50; seed++)
		{
			for (final Theme theme : THEMES)
			{
				for (final int wanted : new int[]{1, 8, 9, 30})
				{
					final List<Role> roles = plan(theme, Dance.JIG, wanted, false, seed);
					// a heavy theme sends some of thirty home: the penguins are light
					assertTrue(theme + " " + roles.size(), roles.size() == wanted
						|| wanted == 30 && theme != Theme.PENGUIN_BAND && roles.size() < wanted);
					for (int i = 0; i < roles.size(); i++)
					{
						final Role role = roles.get(i);
						assertEquals(theme + " " + i, i < 8 ? i * 4 : 86 + (i - 8) * 2, role.arrives);
						assertEquals(i < 8, role.firstWave());
					}
				}
			}
		}
	}

	@Test
	public void e2_theWeight()
	{
		for (final Skill skill : Skill.values())
		{
			final CapeEmote cape = CapeEmote.of(skill);
			for (final Theme theme : THEMES)
			{
				for (int seed = 0; seed < 50; seed++)
				{
					for (final boolean big : new boolean[]{false, true})
					{
						assertEquals(8, plan(skill, theme, 8, big, seed).size());
						for (final int wanted : new int[]{8, 30})
						{
							final int weight = weight(plan(skill, theme, wanted, big, seed));
							assertTrue(theme + " " + skill + " " + weight, weight <= PartyPlan.HEAVIEST);
						}
					}
					final List<Role> roles = plan(skill, theme, 24, true, seed);
					final int weight = weight(roles);
					assertTrue(theme + " " + skill + " " + weight, weight <= PartyPlan.HEAVIEST);
					if (theme == Theme.HUMAN_PARTY)
					{
						checkHumans(skill, roles, weight);
						continue;
					}
					for (int i = 0; i < 8; i++)
					{
						assertSame(Theme.CAPE_DANCERS.get(i), roles.get(i).guest);
						assertEquals(cape, roles.get(i).cape);
						assertTrue(roles.get(i).effect);
					}
					assertSame(theme.special(), roles.get(roles.size() - 1).guest);
				}
			}
		}
	}

	private static void checkHumans(Skill skill, List<Role> roles, int weight)
	{
		assertEquals(24, roles.size());
		int effects = 0;
		for (int i = 0; i < roles.size(); i++)
		{
			assertEquals(CapeEmote.of(skill), roles.get(i).cape);
			if (roles.get(i).effect)
			{
				assertEquals("the first ones of the list", effects, i);
				effects++;
			}
		}
		assertTrue(skill + " " + effects,
			effects == 24 || weight + Fixtures.WEIGHTS.of(CapeEmote.of(skill)) > PartyPlan.HEAVIEST);
		if (skill == Skill.SAILING)
		{
			assertTrue("Sailing " + effects, effects == 9 || effects == 10);
		}
		if (skill == Skill.FISHING)
		{
			assertEquals(24, effects);
		}
	}

	private static List<Role> plan(Skill skill, Theme theme, int wanted, boolean big, int seed)
	{
		return PartyPlan.roles(new Celebration(skill, big ? 99 : 50, big), theme, Dance.JIG, wanted, Fixtures.open(),
			0, new Random(seed), Fixtures.WEIGHTS);
	}

	private static int weight(List<Role> roles)
	{
		int weight = 0;
		for (final Role role : roles)
		{
			weight += Fixtures.WEIGHTS.of(role.guest) + (role.effect ? Fixtures.WEIGHTS.of(role.cape) : 0);
		}
		return weight;
	}

	@Test
	public void t17_theStartOffsets()
	{
		assertOffsets(Dance.HEADBANG, 0, 0, 0, 0);
		assertOffsets(Dance.TWIRL, 0, 5, 10, 15);
		assertOffsets(Dance.HEEL_CLICK, 0, 22, 0, 22);
		assertOffsets(Dance.EVERYONE_DIFFERENT, 0, 17, 34, 51);
	}

	private static void assertOffsets(Dance dance, int... expected)
	{
		final List<Role> roles = plan(Theme.HUMAN_PARTY, dance, expected.length, false, 1);
		for (int number = 0; number < expected.length; number++)
		{
			assertEquals(dance + " " + number, expected[number], roles.get(number).offset);
		}
	}
}

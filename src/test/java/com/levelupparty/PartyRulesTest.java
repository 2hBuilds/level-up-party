package com.levelupparty;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import net.runelite.api.Skill;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** {@link PartyRules}: who gets a party and whether it may start. */
public class PartyRulesTest
{
	private static Celebration picked50(int from, int to, boolean huge)
	{
		return PartyRules.celebrate(new LevelUp(Skill.FISHING, from, to), huge, false, Collections.singleton(50));
	}

	/** A place with nothing in the way. */
	private static Place fine()
	{
		final Place place = new Place();
		place.loggedIn = true;
		place.room = true;
		return place;
	}

	@Test
	public void t07_theListedLevels()
	{
		final Set<Integer> expected = new HashSet<>(Arrays.asList(50, 60, 70));
		assertEquals(expected, PartyRules.pickedLevels("50, 60 ,x, 70,,999,-4"));
	}

	@Test
	public void t08_whichLevelGetsTheParty()
	{
		assertEquals(50, picked50(49, 51, true).level);
		assertNull(picked50(51, 52, true));
		final Celebration huge = picked50(98, 99, true);
		assertEquals(99, huge.level);
		assertTrue(huge.big);
		assertNull(picked50(98, 99, false));
	}

	@Test
	public void t09_thePlaceAndTheFight()
	{
		assertVerdict(Verdict.START, fine(), true);
		final Place out = fine();
		out.loggedIn = false;
		assertVerdict(Verdict.LOGGED_OUT, out, true);
		final Place pvp = fine();
		pvp.pvp = true;
		assertVerdict(Verdict.PVP, pvp, true);
		final Place boat = fine();
		boat.onBoat = true;
		assertVerdict(Verdict.BOAT, boat, true);
		final Place fake = fine();
		fake.fakeLevels = true;
		assertVerdict(Verdict.FAKE_LEVELS, fake, true);
		assertTrue(PartyRules.verdict(fake, true).skips());
		final Place full = fine();
		full.room = false;
		assertVerdict(Verdict.NO_ROOM, full, true);

		final Place fight = fine();
		fight.fighting = true;
		assertVerdict(Verdict.START, fight, true);
		assertVerdict(Verdict.FIGHT, fight, false);
		fight.instanced = true;
		assertVerdict(Verdict.FIGHT, fight, true);
	}

	private static void assertVerdict(Verdict expected, Place place, boolean duringFights)
	{
		final Verdict verdict = PartyRules.verdict(place, duringFights);
		assertEquals(expected, verdict);
		assertEquals(expected == Verdict.START, verdict.starts());
		assertEquals(expected == Verdict.FAKE_LEVELS, verdict.skips());
		assertFalse(verdict.starts() && verdict.skips());
	}

	/** What the button shows: low levels and high ones, every skill, and never one that nobody can gain. */
	@Test
	public void h8_anExampleIsAnyLevelBelow99()
	{
		final Set<Skill> skills = new HashSet<>();
		int low = 0;
		for (int seed = 0; seed < 5000; seed++)
		{
			final Celebration what = PartyRules.example(new Random(seed));
			assertFalse(what.big);
			assertTrue(what.skill + " " + what.level, what.level <= 98 && what.level >= (what.skill == Skill.HITPOINTS ? 11 : 2));
			skills.add(what.skill);
			low += what.level <= 30 ? 1 : 0;
		}
		assertEquals(Skill.values().length, skills.size());
		assertTrue("low ones: " + low, low > 1200 && low < 1800);
	}
}

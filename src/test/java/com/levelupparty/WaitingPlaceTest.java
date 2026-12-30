package com.levelupparty;

import net.runelite.api.Skill;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

/** {@link WaitingPlace}: the one level that waits. */
public class WaitingPlaceTest
{
	private static Celebration level(Skill skill, int level)
	{
		return new Celebration(skill, level, level == 99);
	}

	@Test
	public void t10_oneWaitingPlace()
	{
		final WaitingPlace place = new WaitingPlace();
		place.offer(level(Skill.FISHING, 70));
		place.offer(level(Skill.FISHING, 71));
		assertEquals(71, place.waiting().level);

		place.offer(level(Skill.FISHING, 99));
		place.offer(level(Skill.FISHING, 71));
		assertEquals(99, place.waiting().level);

		place.offer(level(Skill.COOKING, 99));
		assertEquals(Skill.COOKING, place.waiting().skill);

		place.clear();
		assertNull(place.waiting());
	}

	/** What came since the last tick can be taken back, and nothing else. */
	@Test
	public void t10b_takenBack()
	{
		final WaitingPlace place = new WaitingPlace();
		place.offer(level(Skill.ATTACK, 99));
		place.takeBack();
		assertNull(place.waiting());

		final Celebration earlier = level(Skill.FISHING, 70);
		place.offer(earlier);
		place.settle();
		place.offer(level(Skill.ATTACK, 99));
		place.takeBack();
		assertSame(earlier, place.waiting());

		place.clear();
		place.takeBack();
		assertNull(place.waiting());
	}
}

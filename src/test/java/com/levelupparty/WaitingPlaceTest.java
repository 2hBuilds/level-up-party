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
		place.offer(level(Skill.FISHING, 70), 1);
		place.offer(level(Skill.FISHING, 71), 2);
		assertEquals(71, place.waiting(3).level);

		place.offer(level(Skill.FISHING, 99), 4);
		place.offer(level(Skill.FISHING, 71), 5);
		assertEquals(99, place.waiting(6).level);

		place.offer(level(Skill.COOKING, 99), 7);
		assertEquals(Skill.COOKING, place.waiting(8).skill);

		place.clear();
		assertNull(place.waiting(9));
		final Celebration late = level(Skill.FISHING, 70);
		place.offer(late, 100);
		assertSame(late, place.waiting(1100));
		assertNull(place.waiting(1101));
		assertNull(place.waiting(1100));
	}
}

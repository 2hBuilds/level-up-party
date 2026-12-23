package com.levelupparty;

import java.util.Collections;
import net.runelite.api.Skill;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** {@link LevelWatcher}: level-ups from XP alone. */
public class LevelWatcherTest
{
	private static LevelWatcher seeded(int xp)
	{
		final LevelWatcher watcher = new LevelWatcher();
		watcher.xpChanged(Skill.FISHING, xp, false);
		return watcher;
	}

	@Test
	public void t01_theFirstReportOnlyStores()
	{
		assertNull(new LevelWatcher().xpChanged(Skill.FISHING, 1_986_068, false));
	}

	@Test
	public void t02_oneMoreXpIsLevelEighty()
	{
		final LevelUp up = seeded(1_986_067).xpChanged(Skill.FISHING, 1_986_068, false);
		assertEquals(Skill.FISHING, up.skill);
		assertEquals(79, up.from);
		assertEquals(80, up.to);
		assertTrue(up.crossed(80));
		assertFalse(up.crossed(79));
		assertFalse(up.crossed(81));
	}

	@Test
	public void t03_theSameOrLessXpIsNothing()
	{
		final LevelWatcher watcher = seeded(1_986_068);
		assertNull(watcher.xpChanged(Skill.FISHING, 1_986_068, false));
		assertNull(watcher.xpChanged(Skill.FISHING, 1_000, false));
	}

	@Test
	public void t04_aLampCrossesManyLevels()
	{
		final LevelUp up = seeded(0).xpChanged(Skill.FISHING, 14_833, false);
		assertEquals(1, up.from);
		assertEquals(31, up.to);
		assertTrue(up.crossed(2));
		assertEquals(31, PartyRules.celebrate(up, true, true, Collections.emptySet()).level);
	}

	@Test
	public void t05_afterAResetTheNextReportOnlyStores()
	{
		final LevelWatcher watcher = seeded(100);
		watcher.reset();
		assertNull(watcher.xpChanged(Skill.FISHING, 5_000_000, false));
	}

	@Test
	public void t06_levelsPastNinetyNine()
	{
		assertNull(seeded(14_391_159).xpChanged(Skill.FISHING, 14_391_160, false));
		final LevelWatcher watcher = seeded(14_391_159);
		assertEquals(100, watcher.xpChanged(Skill.FISHING, 14_391_160, true).to);
		assertEquals(126, watcher.xpChanged(Skill.FISHING, 188_884_740, true).to);
		assertNull(watcher.xpChanged(Skill.FISHING, 200_000_000, true));
	}
}

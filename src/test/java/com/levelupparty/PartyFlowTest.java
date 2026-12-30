package com.levelupparty;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.google.inject.Guice;
import java.awt.Component;
import java.awt.Container;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.swing.AbstractButton;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import net.runelite.api.Actor;
import net.runelite.api.Client;
import net.runelite.api.CollisionDataFlag;
import net.runelite.api.Experience;
import net.runelite.api.GameState;
import net.runelite.api.Hitsplat;
import net.runelite.api.RuneLiteObjectController;
import net.runelite.api.Skill;
import net.runelite.api.WorldType;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.events.BeforeRender;
import net.runelite.api.events.ClientTick;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.HitsplatApplied;
import net.runelite.api.events.StatChanged;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayManager;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

/** The real plugin on a stand-in client: a level-up, the party it throws and everything that ends it. */
public class PartyFlowTest
{
	/** The settings, as a test sets them. */
	private static final class Settings implements LevelUpPartyConfig
	{
		private Theme theme = Theme.HUMAN_PARTY;
		private When when = When.EVERY_LEVEL;
		private String levels = "50, 60, 70, 80, 90, 99";
		private int guests = 8;
		private int seconds = 10;
		private boolean hugeAt99 = true;
		private boolean duringFights = true;
		private boolean inRaids;
		private boolean inPvp;
		private boolean speech = true;

		@Override
		public Theme theme()
		{
			return theme;
		}

		@Override
		public When when()
		{
			return when;
		}

		@Override
		public String levels()
		{
			return levels;
		}

		@Override
		public int guests()
		{
			return guests;
		}

		@Override
		public int seconds()
		{
			return seconds;
		}

		@Override
		public boolean hugeAt99()
		{
			return hugeAt99;
		}

		@Override
		public boolean duringFights()
		{
			return duringFights;
		}

		@Override
		public boolean inRaids()
		{
			return inRaids;
		}

		@Override
		public boolean inPvp()
		{
			return inPvp;
		}

		@Override
		public boolean speech()
		{
			return speech;
		}
	}

	/** A party of ten seconds is gone after so many client ticks, its last puff of smoke included. */
	private static final int WHOLE_PARTY = 500 + 47 + 1;
	private static final int ALL_THERE = 100;
	/** A big party's first wave is there and nobody else yet, and so many ticks later everybody is. */
	private static final int FIRST_WAVE_THERE = 81;
	private static final int SECOND_WAVE_TOO = 70;
	private static final List<String> GREY_LINES = greyLines();

	private FakeClient fake;
	private Settings settings;
	private LevelUpPartyPlugin plugin;
	private Overlay overlay;
	private LevelUpPartyPanel panel;

	@Before
	public void setUp()
	{
		fresh();
	}

	@Test
	public void t29_aWholePartyLeavesNothingBehind() throws Exception
	{
		start();
		levelUp(Skill.COOKING, 50);
		tick();
		frames(ALL_THERE);
		assertEquals(8, bodies().size());
		assertFalse(said().isEmpty());
		assertEquals(Verdict.PARTY_ON, line());
		frames(WHOLE_PARTY);
		assertNothingLeft();
		assertTrue("guests and smoke: " + fake.registers, fake.registers >= 3 * 8);
		tick();
		assertEquals(Verdict.START.words(), line());
	}

	@Test
	public void t29_aPartyCutShortLeavesNothingBehind()
	{
		final Map<String, Runnable> reasons = new HashMap<>();
		reasons.put("HOPPING", () -> state(GameState.HOPPING));
		reasons.put("LOGIN_SCREEN", () -> state(GameState.LOGIN_SCREEN));
		reasons.put("CONNECTION_LOST", () -> state(GameState.CONNECTION_LOST));
		reasons.put("no local player", () ->
		{
			fake.noPlayer = true;
			frames(1);
		});
		reasons.put("the Wilderness", () ->
		{
			fake.varbits.put(VarbitID.INSIDE_WILDERNESS, 1);
			tick();
		});
		reasons.put("a PvP area", () ->
		{
			fake.varbits.put(VarbitID.PVP_AREA_CLIENT, 1);
			tick();
		});
		reasons.put("a boss fight", () ->
		{
			boss();
			tick();
		});
		reasons.put("the pause", () -> plugin.togglePause());
		reasons.put("shutDown", () -> plugin.shutDown());

		for (final Map.Entry<String, Runnable> reason : reasons.entrySet())
		{
			for (final boolean loading : new boolean[]{false, true})
			{
				final String why = reason.getKey() + (loading ? " while loading" : "");
				fresh();
				start();
				levelUp(Skill.COOKING, 50);
				tick();
				frames(ALL_THERE);
				assertEquals(why, 8, bodies().size());
				assertFalse(why, said().isEmpty());
				if (loading)
				{
					state(GameState.LOADING);
				}

				reason.getValue().run();
				assertTrue(why, fake.registered.isEmpty());
				assertEquals(why, fake.registers, fake.removes);
				assertTrue(why, said().isEmpty());

				final int registers = fake.registers;
				fake.noPlayer = false;
				fake.varbits.clear();
				state(GameState.LOGGED_IN);
				frames(ALL_THERE);
				assertEquals("back again after " + why, registers, fake.registers);
				assertTrue(why, said().isEmpty());
				assertEquals(why, java.util.Collections.emptyList(), fake.violations);
			}
		}
	}

	@Test
	public void c1_nothingAtLogin()
	{
		final Skill[] skills = Skill.values();
		for (final Skill skill : skills)
		{
			fake.xp.put(skill, Experience.getXpForLevel(40));
		}
		fake.state = GameState.LOGIN_SCREEN;
		start();
		state(GameState.LOGIN_SCREEN);
		state(GameState.LOGGING_IN);
		state(GameState.LOGGED_IN);
		reportZeroThenReal();
		tick();
		tick();
		frames(ALL_THERE);
		assertEquals(0, fake.registers);

		levelUp(Skill.COOKING, 41);
		tick();
		frames(ALL_THERE);
		assertEquals(8, bodies().size());

		state(GameState.HOPPING);
		final int registers = fake.registers;
		state(GameState.LOGGED_IN);
		reportZeroThenReal();
		tick();
		tick();
		frames(ALL_THERE);
		assertEquals(registers, fake.registers);

		levelUp(Skill.COOKING, 42);
		tick();
		frames(ALL_THERE);
		assertEquals(8, bodies().size());
	}

	private void reportZeroThenReal()
	{
		for (final Skill skill : Skill.values())
		{
			plugin.onStatChanged(new StatChanged(skill, 0, 1, 1));
		}
		tick();
		for (final Skill skill : Skill.values())
		{
			report(skill);
		}
	}

	@Test
	public void c2_itWaits() throws Exception
	{
		itWaits(Verdict.PVP, () -> fake.varbits.put(VarbitID.INSIDE_WILDERNESS, 1), () -> fake.varbits.clear());
		itWaits(Verdict.PVP, () -> fake.varbits.put(VarbitID.PVP_AREA_CLIENT, 1), () -> fake.varbits.clear());
		itWaits(Verdict.RAID, () -> fake.varbits.put(VarbitID.RAIDS_CLIENT_INDUNGEON, 1), () -> fake.varbits.clear());
		itWaits(Verdict.BOSS, this::boss, () -> fake.varbits.clear());
		itWaits(Verdict.CUTSCENE, () -> fake.varbits.put(VarbitID.CUTSCENE_STATUS, 1), () -> fake.varbits.clear());
		itWaits(Verdict.BOAT, () -> fake.onBoat = true, () -> fake.onBoat = false);
		itWaits(Verdict.NO_ROOM, () -> shutIn(CollisionDataFlag.BLOCK_MOVEMENT_FULL), () -> shutIn(0));

		// a fight in an instance: not between two waves either, only when the player has left it
		for (final boolean onThePlayer : new boolean[]{true, false})
		{
			itWaits(Verdict.RAID, () ->
			{
				fake.instanced = true;
				hit(onThePlayer);
			}, () -> fake.instanced = false);
		}
		// an instance without a fight, such as the player's own house, stops nothing
		fresh();
		fake.instanced = true;
		start();
		levelUp(Skill.COOKING, 50);
		tick();
		frames(ALL_THERE);
		assertEquals(8, bodies().size());

		// a fight with "Party during fights" off; the hit is on the player or theirs
		for (final boolean onThePlayer : new boolean[]{true, false})
		{
			fresh();
			settings.duringFights = false;
			start();
			levelUp(Skill.COOKING, 50);
			hit(onThePlayer);
			for (int i = 0; i < 8; i++)
			{
				tick();
				frames(30);
				assertEquals(0, fake.registers);
				assertEquals(Verdict.FIGHT.words(), line());
			}
			tick();
			frames(ALL_THERE);
			assertEquals(8, bodies().size());
		}

		// somebody else's fight stops nothing
		fresh();
		settings.duringFights = false;
		start();
		final HitsplatApplied other = new HitsplatApplied();
		other.setActor(mock(Actor.class));
		other.setHitsplat(mock(Hitsplat.class));
		plugin.onHitsplatApplied(other);
		levelUp(Skill.COOKING, 50);
		tick();
		frames(ALL_THERE);
		assertEquals(8, bodies().size());
	}

	private void itWaits(Verdict why, Runnable there, Runnable over) throws Exception
	{
		fresh();
		start();
		there.run();
		levelUp(Skill.COOKING, 50);
		for (int i = 0; i < 20; i++)
		{
			tick();
			frames(30);
		}
		assertEquals(why.name(), 0, fake.registers);
		assertEquals(why.words(), line());
		over.run();
		tick();
		assertEquals(Verdict.PARTY_ON, line());
		frames(ALL_THERE);
		assertEquals(why.name(), 8, bodies().size());
	}

	/**
	 * The user, 2026-12-29, on an LMS Casual world where no party would start: "it should work in every world". The prompt's
	 * list of worlds without parties is gone; on a PvP world only its dangerous parts wait.
	 */
	@Test
	public void c3_onEveryWorld() throws Exception
	{
		for (final WorldType type : WorldType.values())
		{
			fresh();
			fake.worldTypes.add(type);
			start();
			tick();
			assertEquals(type.name(), Verdict.START.words(), line());
			levelUp(Skill.COOKING, 50);
			tick();
			frames(ALL_THERE);
			assertEquals(type.name(), 8, bodies().size());
			frames(WHOLE_PARTY);
			assertNothingLeft();

			plugin.throwParty(false);
			frames(ALL_THERE);
			assertEquals(type.name(), 8, bodies().size());
		}
	}

	/** The two switches: a level gained there gets its party there, and going in ends none. */
	@Test
	public void c12_thereTooWhenThePlayerWantsIt() throws Exception
	{
		final Map<String, Runnable> places = new HashMap<>();
		places.put("the Wilderness", () -> fake.varbits.put(VarbitID.INSIDE_WILDERNESS, 1));
		places.put("a PvP area", () -> fake.varbits.put(VarbitID.PVP_AREA_CLIENT, 1));
		places.put("a raid", () -> fake.varbits.put(VarbitID.RAIDS_CLIENT_INDUNGEON, 1));
		places.put("a boss", this::boss);
		places.put("a fight in an instance", () ->
		{
			fake.instanced = true;
			hit(true);
		});
		for (final Map.Entry<String, Runnable> place : places.entrySet())
		{
			final String where = place.getKey();
			final boolean pvp = where.equals("the Wilderness") || where.equals("a PvP area");
			fresh();
			settings.inPvp = pvp;
			settings.inRaids = !pvp;
			start();
			levelUp(Skill.COOKING, 50);
			tick();
			frames(ALL_THERE);
			place.getValue().run();
			tick();
			frames(1);
			assertEquals("went into " + where, 8, bodies().size());
			frames(WHOLE_PARTY);
			assertNothingLeft();

			levelUp(Skill.COOKING, 51);
			tick();
			frames(ALL_THERE);
			assertEquals("gained in " + where, 8, bodies().size());

			// switched off in the middle of it: the party is over at once
			settings.inPvp = false;
			settings.inRaids = false;
			tick();
			assertNothingLeft();
		}
	}

	/** However long it takes: the level waits until the player logs out. It was given up after ten minutes before. */
	@Test
	public void c14_aLevelWaitsAsLongAsItTakes() throws Exception
	{
		start();
		fake.varbits.put(VarbitID.RAIDS_CLIENT_INDUNGEON, 1);
		levelUp(Skill.COOKING, 99);
		for (int i = 0; i < 6000; i++)
		{
			tick();
		}
		assertEquals(0, fake.registers);
		// a hop on the way is no logout
		state(GameState.HOPPING);
		state(GameState.LOGGED_IN);
		fake.varbits.clear();
		tick();
		frames(FIRST_WAVE_THERE + SECOND_WAVE_TOO);
		assertEquals(24, bodies().size());

		fresh();
		start();
		fake.varbits.put(VarbitID.RAIDS_CLIENT_INDUNGEON, 1);
		levelUp(Skill.COOKING, 99);
		tick();
		state(GameState.LOGIN_SCREEN);
		fake.varbits.clear();
		state(GameState.LOGGED_IN);
		for (int i = 0; i < 5; i++)
		{
			tick();
			frames(30);
		}
		assertEquals("logged out", 0, fake.registers);
	}

	/**
	 * The hit that gives the level can be the first of the fight: the party has begun and the next moment it is a boss
	 * fight. A party that had hardly begun comes back later; one that was seen does not come twice.
	 */
	@Test
	public void c15_cutShortAtTheStartItComesBack() throws Exception
	{
		for (final boolean early : new boolean[]{true, false})
		{
			fresh();
			start();
			levelUp(Skill.COOKING, 50);
			tick();
			frames(early ? 60 : 400);
			boss();
			tick();
			assertNothingLeft();
			assertEquals(early ? Verdict.BOSS.words() : Verdict.START.words(), line());
			final int registers = fake.registers;
			fake.varbits.clear();
			tick();
			frames(ALL_THERE);
			assertEquals(early ? 8 : 0, bodies().size());
			assertEquals(early, fake.registers > registers);
		}

		// a newer level goes first, but not before a 99
		for (final boolean first99 : new boolean[]{true, false})
		{
			fresh();
			fake.xp.put(Skill.FISHING, Experience.getXpForLevel(60));
			start();
			levelUp(Skill.COOKING, first99 ? 99 : 50);
			tick();
			frames(30);
			levelUp(Skill.FISHING, 61);
			boss();
			tick();
			assertNothingLeft();
			fake.varbits.clear();
			tick();
			assertSaid(first99 ? "99 Cooking" : "61 Fishing", saidToTheEnd());
			tick();
			frames(ALL_THERE);
			assertNothingLeft();
		}
	}

	/** "Pause until logout", the user's wish of 2026-12-29. */
	@Test
	public void c16_thePause() throws Exception
	{
		start();
		levelUp(Skill.COOKING, 50);
		tick();
		frames(400);
		plugin.togglePause();
		assertNothingLeft();
		assertEquals(Verdict.PAUSED.words(), line());
		assertEquals("Resume parties", pauseButton());

		// levels wait, over a hop too, and the buttons work all the same
		levelUp(Skill.COOKING, 51);
		tick();
		levelUp(Skill.COOKING, 52);
		state(GameState.HOPPING);
		state(GameState.LOGGED_IN);
		for (int i = 0; i < 5; i++)
		{
			tick();
			frames(30);
		}
		assertNothingLeft();
		assertEquals(Verdict.PAUSED.words(), line());
		plugin.throwParty(false);
		tick();
		frames(ALL_THERE);
		assertEquals("a button's party", 8, bodies().size());
		frames(WHOLE_PARTY);
		assertNothingLeft();
		tick();
		assertEquals(Verdict.PAUSED.words(), line());

		// resumed: the newest of them gets its party, once
		plugin.togglePause();
		assertEquals("Pause until logout", pauseButton());
		tick();
		assertSaid("52 Cooking", saidToTheEnd());
		tick();
		frames(ALL_THERE);
		assertNothingLeft();

		// paused, and off again by itself at the next login
		plugin.togglePause();
		levelUp(Skill.COOKING, 53);
		tick();
		state(GameState.LOGIN_SCREEN);
		assertEquals("Pause until logout", pauseButton());
		state(GameState.LOGGING_IN);
		state(GameState.LOGGED_IN);
		for (int i = 0; i < 5; i++)
		{
			tick();
			frames(30);
		}
		assertNothingLeft();
		assertEquals(Verdict.START.words(), line());
		levelUp(Skill.COOKING, 54);
		tick();
		frames(ALL_THERE);
		assertEquals(8, bodies().size());

		// it ends a button's party too
		plugin.throwParty(false);
		frames(ALL_THERE);
		plugin.togglePause();
		assertNothingLeft();
	}

	/** Only a boss's bar that is on screen: not an ordinary monster's, nor numbers left over from an earlier fight. */
	@Test
	public void c17_whatIsNoBossFight()
	{
		for (int i = 0; i < 3; i++)
		{
			fresh();
			start();
			boss();
			if (i == 0)
			{
				fake.varbits.put(VarbitID.HPBAR_HUD_BOSS, 0);
			}
			else if (i == 1)
			{
				fake.barShown = false;
			}
			else
			{
				fake.varbits.put(VarbitID.HPBAR_HUD_BASEHP, 0);
			}
			levelUp(Skill.COOKING, 50);
			tick();
			frames(ALL_THERE);
			assertEquals("case " + i, 8, bodies().size());
		}
	}

	/**
	 * A Last Man Standing match lends the player levels up to 99 and takes them back after it. None of that is a level
	 * gained, whether the XP comes before the word that the match is on or after it.
	 */
	@Test
	public void c13_theLevelsOfAMatchAreNotThePlayers() throws Exception
	{
		for (final boolean xpFirst : new boolean[]{true, false})
		{
			fresh();
			fake.worldTypes.add(WorldType.LAST_MAN_STANDING);
			fake.xp.put(Skill.ATTACK, Experience.getXpForLevel(60));
			fake.xp.put(Skill.DEFENCE, Experience.getXpForLevel(90));
			start();
			tick();
			if (!xpFirst)
			{
				fake.varbits.put(VarbitID.BR_INGAME, 1);
			}
			levelUp(Skill.ATTACK, 99);
			levelUp(Skill.DEFENCE, 75);
			fake.varbits.put(VarbitID.BR_INGAME, 1);
			for (int i = 0; i < 5; i++)
			{
				tick();
				frames(30);
			}
			levelUp(Skill.STRENGTH, 99);
			tick();
			frames(ALL_THERE);
			assertEquals("in the match", 0, fake.registers);

			// the player's own levels come back, one of them higher than the match's
			if (xpFirst)
			{
				levelUp(Skill.ATTACK, 60);
				levelUp(Skill.DEFENCE, 90);
			}
			fake.varbits.clear();
			levelUp(Skill.ATTACK, 60);
			levelUp(Skill.DEFENCE, 90);
			levelUp(Skill.STRENGTH, 1);
			for (int i = 0; i < 5; i++)
			{
				tick();
				frames(30);
			}
			assertEquals("after the match", 0, fake.registers);

			levelUp(Skill.ATTACK, 61);
			tick();
			frames(ALL_THERE);
			assertEquals("a level of the player's own", 8, bodies().size());
			assertSaid("61 Attack", saidToTheEnd());
		}

		// a level that was waiting before the match is not lost with it
		fresh();
		start();
		fake.onBoat = true;
		levelUp(Skill.COOKING, 50);
		tick();
		levelUp(Skill.ATTACK, 99);
		fake.varbits.put(VarbitID.BR_INGAME, 1);
		tick();
		tick();
		fake.varbits.clear();
		levelUp(Skill.ATTACK, 1);
		tick();
		tick();
		fake.onBoat = false;
		tick();
		assertSaid("50 Cooking", saidToTheEnd());
	}

	@Test
	public void c4_oneAtATime()
	{
		start();
		levelUp(Skill.COOKING, 50);
		tick();
		frames(ALL_THERE);
		levelUp(Skill.FISHING, 60);
		tick();
		frames(10);
		assertEquals(8, bodies().size());
		frames(WHOLE_PARTY);
		assertNothingLeft();
		tick();
		frames(ALL_THERE);
		assertEquals("the one that waited", 8, bodies().size());
		frames(WHOLE_PARTY);
		tick();
		frames(ALL_THERE);
		assertNothingLeft();

		// a 99 is not pushed out by a 71
		fresh();
		fake.xp.put(Skill.ATTACK, Experience.getXpForLevel(98));
		fake.xp.put(Skill.FISHING, Experience.getXpForLevel(70));
		start();
		levelUp(Skill.COOKING, 50);
		tick();
		levelUp(Skill.ATTACK, 99);
		levelUp(Skill.FISHING, 71);
		frames(WHOLE_PARTY);
		tick();
		frames(FIRST_WAVE_THERE);
		assertEquals(8, bodies().size());
		frames(SECOND_WAVE_TOO);
		assertEquals(24, bodies().size());
		assertTrue(fake.scene().contains(CapeEmote.of(Skill.ATTACK).effectModel()));
		frames(900);
		tick();
		frames(ALL_THERE);
		assertNothingLeft();

		// the login screen empties the waiting place
		fresh();
		start();
		levelUp(Skill.COOKING, 50);
		tick();
		levelUp(Skill.FISHING, 60);
		state(GameState.LOGIN_SCREEN);
		final int registers = fake.registers;
		state(GameState.LOGGING_IN);
		state(GameState.LOGGED_IN);
		tick();
		tick();
		tick();
		frames(ALL_THERE);
		assertEquals(registers, fake.registers);
	}

	/** Levels gained within seconds, as a beginner does: after the party that is on comes the newest one's, and no other. */
	@Test
	public void c10_quickLevelsSkipToTheNewest()
	{
		start();
		levelUp(Skill.FLETCHING, 2);
		tick();
		frames(ALL_THERE);
		assertEquals(8, bodies().size());
		for (int level = 3; level <= 6; level++)
		{
			levelUp(Skill.FLETCHING, level);
			tick();
		}
		assertSaid("2 Fletching", saidToTheEnd());

		tick();
		frames(ALL_THERE);
		assertEquals(8, bodies().size());
		assertSaid("6 Fletching", saidToTheEnd());

		tick();
		frames(ALL_THERE);
		assertEquals("levels 3, 4 and 5 are skipped", 0, bodies().size());
		assertNothingLeft();
	}

	/** A long party: when all have had their turn, everybody still has something to say. */
	@Test
	public void c11_nobodyFallsSilent()
	{
		settings.seconds = 20;
		start();
		levelUp(Skill.COOKING, 50);
		tick();
		frames(400);
		for (int t = 400; t < 900; t += 25)
		{
			frames(25);
			assertTrue("at " + t + ": " + said(), said().size() >= 6);
		}
	}

	@Test
	public void c5_theButtons() throws Exception
	{
		fake.xp.put(Skill.COOKING, Experience.getXpForLevel(42));
		fake.xp.put(Skill.FISHING, Experience.getXpForLevel(30));
		start();
		plugin.throwParty(false);
		assertEquals(Verdict.PARTY_ON, line());
		frames(ALL_THERE);
		assertEquals(8, bodies().size());
		// pressed again with another number of guests: the party makes way for the new one
		settings.guests = 3;
		plugin.throwParty(false);
		assertEquals(Verdict.PARTY_ON, line());
		assertEquals("the old guests are gone at once", 0, bodies().size());
		frames(ALL_THERE);
		assertEquals(3, bodies().size());
		settings.guests = 8;
		assertExample(saidToTheEnd());
		assertNothingLeft();

		fake.xp.put(Skill.FISHING, Experience.getXpForLevel(30) + 1);
		report(Skill.FISHING);
		// any level and skill, another one each time, whatever the player has
		final Set<String> examples = new HashSet<>();
		for (int i = 0; i < 6; i++)
		{
			plugin.throwParty(false);
			examples.add(assertExample(saidToTheEnd()));
		}
		assertTrue(examples.toString(), examples.size() >= 4);

		plugin.throwParty(true);
		frames(FIRST_WAVE_THERE);
		assertEquals(8, bodies().size());
		frames(SECOND_WAVE_TOO);
		assertEquals(24, bodies().size());
		assertTrue(fake.scene().contains(CapeEmote.of(Skill.FISHING).effectModel()));
		assertSaid("99 fishing", saidToTheEnd());
		assertNothingLeft();

		refused(Verdict.LOGGED_OUT, () -> fake.state = GameState.LOGIN_SCREEN,
			() -> fake.state = GameState.LOGGED_IN);
		refused(Verdict.BOAT, () -> fake.onBoat = true, () -> fake.onBoat = false);
		refused(Verdict.NO_ROOM, () -> shutIn(CollisionDataFlag.BLOCK_MOVEMENT_FULL), () -> shutIn(0));
	}

	/** Whoever presses the button wants a party: no place where a level's party waits stops it, or ends it. */
	@Test
	public void c5b_theButtonsWorkWhereALevelWaits() throws Exception
	{
		final Runnable[] places = {
			() -> fake.varbits.put(VarbitID.INSIDE_WILDERNESS, 1),
			() -> fake.varbits.put(VarbitID.PVP_AREA_CLIENT, 1),
			() -> fake.varbits.put(VarbitID.RAIDS_CLIENT_INDUNGEON, 1),
			() -> fake.varbits.put(VarbitID.CUTSCENE_STATUS, 1),
			() -> fake.varbits.put(VarbitID.BR_INGAME, 1),
			this::boss,
			() -> hit(true),
			() ->
			{
				fake.instanced = true;
				hit(true);
			},
		};
		for (int i = 0; i < places.length; i++)
		{
			fresh();
			settings.duringFights = false;
			start();
			places[i].run();
			tick();
			plugin.throwParty(false);
			assertEquals("place " + i, Verdict.PARTY_ON, line());
			for (int j = 0; j < 5; j++)
			{
				tick();
				frames(ALL_THERE / 5);
			}
			assertEquals("place " + i, 8, bodies().size());
			frames(WHOLE_PARTY);
			assertNothingLeft();
		}
	}

	private void refused(Verdict why, Runnable there, Runnable over) throws Exception
	{
		fresh();
		start();
		there.run();
		plugin.throwParty(false);
		assertEquals(why.words(), line());
		over.run();
		for (int i = 0; i < 7; i++)
		{
			tick();
			assertEquals(why.words(), line());
		}
		tick();
		assertEquals(Verdict.START.words(), line());
		frames(ALL_THERE);
		assertEquals(why.name(), 0, fake.registers);
	}

	@Test
	public void c6_theModelsAreReady()
	{
		settings.theme = Theme.ANIMAL_FARM;
		fake.state = GameState.LOGIN_SCREEN;
		start();
		frames(20);
		assertTrue(fake.asked.isEmpty());
		logIn();
		assertLoadedOneATick(Theme.ANIMAL_FARM);

		settings.theme = Theme.GOBLIN_MOB;
		final ConfigChanged changed = new ConfigChanged();
		changed.setGroup(LevelUpPartyConfig.GROUP);
		changed.setKey(LevelUpPartyConfig.THEME);
		plugin.onConfigChanged(changed);
		assertLoadedOneATick(Theme.GOBLIN_MOB);

		state(GameState.LOGIN_SCREEN);
		fake.asked.clear();
		logIn();
		assertLoadedOneATick(Theme.GOBLIN_MOB);

		for (int i = 0; i < 12; i++)
		{
			surpriseMeThrowsTheLoadedTheme();
		}
	}

	private void surpriseMeThrowsTheLoadedTheme()
	{
		fresh();
		settings.theme = Theme.SURPRISE_ME;
		fake.state = GameState.LOGIN_SCREEN;
		start();
		logIn();
		tick();
		tick();
		frames(ALL_THERE);
		final Theme first = loaded(null);
		levelUp(Skill.COOKING, 50);
		tick();
		frames(ALL_THERE);
		assertThemeCame(first);
		frames(WHOLE_PARTY);
		frames(ALL_THERE);
		final Theme second = loaded(first);
		levelUp(Skill.COOKING, 51);
		tick();
		frames(ALL_THERE);
		assertThemeCame(second);
	}

	/** The theme whose models were read ahead: told by its special guest, which only the Human Party has not. */
	private Theme loaded(Theme before)
	{
		final List<Theme> found = new ArrayList<>();
		for (final Theme theme : Theme.values())
		{
			if (theme != before && theme.special() != null
				&& fake.asked.contains(FakeClient.modelOf(theme.special().npc())))
			{
				found.add(theme);
			}
		}
		assertTrue("loaded: " + found, found.size() <= 1);
		return found.isEmpty() ? Theme.HUMAN_PARTY : found.get(0);
	}

	private void assertThemeCame(Theme theme)
	{
		assertEquals(8, bodies().size());
		assertTrue(theme + ": " + bodies(), models(theme.cast()).containsAll(bodies()));
	}

	private void assertLoadedOneATick(Theme theme)
	{
		final Set<Integer> wanted = models(theme.cast());
		wanted.add(FakeClient.modelOf(theme.special().npc()));
		wanted.addAll(models(Theme.CAPE_DANCERS));
		final Set<Integer> seen = new HashSet<>();
		for (int i = 0; i < 300; i++)
		{
			final int before = fake.asked.size();
			frames(1);
			final Set<Integer> now = new HashSet<>(fake.asked.subList(before, fake.asked.size()));
			now.removeIf(id -> id < FakeClient.modelOf(0));
			assertTrue("one a tick: " + now, now.size() <= 1);
			seen.addAll(now);
		}
		// what is built already is not asked for again
		final Set<Integer> ever = new HashSet<>(fake.asked);
		assertTrue(theme + " missing from " + ever, ever.containsAll(wanted));
		assertTrue(wanted.containsAll(seen));
		assertFalse(seen.isEmpty());
	}

	@Test
	public void c7_theSettings() throws Exception
	{
		settings.speech = false;
		start();
		plugin.throwParty(false);
		assertTrue(saidToTheEnd().isEmpty());
		assertTrue(fake.registers > 0);

		fresh();
		settings.when = LevelUpPartyConfig.When.LEVELS_I_PICK;
		settings.levels = "50";
		fake.xp.put(Skill.COOKING, Experience.getXpForLevel(49));
		start();
		levelUp(Skill.COOKING, 51);
		tick();
		frames(ALL_THERE);
		assertEquals(8, bodies().size());
		frames(WHOLE_PARTY);
		tick();
		assertEquals(Verdict.PICKED_LEVELS, line());
		final int registers = fake.registers;
		levelUp(Skill.COOKING, 52);
		tick();
		frames(ALL_THERE);
		assertEquals(registers, fake.registers);

		fresh();
		settings.hugeAt99 = false;
		fake.xp.put(Skill.COOKING, Experience.getXpForLevel(98));
		start();
		levelUp(Skill.COOKING, 99);
		tick();
		frames(ALL_THERE);
		assertEquals(8, bodies().size());
		assertFalse(fake.scene().contains(CapeEmote.of(Skill.COOKING).effectModel()));
		frames(WHOLE_PARTY - 1 - ALL_THERE);
		assertFalse(fake.registered.isEmpty());
		frames(1);
		assertNothingLeft();

		fresh();
		settings.seconds = 5;
		settings.guests = 12;
		start();
		levelUp(Skill.COOKING, 50);
		tick();
		frames(150);
		assertEquals(12, bodies().size());
		frames(250 + 47 - 150);
		assertFalse(fake.registered.isEmpty());
		frames(1);
		assertNothingLeft();
	}

	@Test
	public void c8_itStaysWhereItHappened()
	{
		start();
		levelUp(Skill.COOKING, 50);
		tick();
		frames(ALL_THERE);
		final Map<RuneLiteObjectController, LocalPoint> stood = new HashMap<>();
		for (final RuneLiteObjectController object : fake.registered)
		{
			stood.put(object, object.getLocation());
		}
		assertEquals(8, stood.size());
		for (final int away : new int[]{13, 30})
		{
			fake.at = FakeClient.HERE.plus(away * Moves.TILE, 0);
			frames(50);
			assertStillThere(stood);
		}
		fake.plane = 1;
		frames(50);
		assertStillThere(stood);
		// 250 ticks so far
		frames(WHOLE_PARTY - 1 - 250);
		assertFalse(fake.registered.isEmpty());
		frames(1);
		assertNothingLeft();

		// an area load: the new scene's corner is sixteen tiles further east
		fresh();
		start();
		levelUp(Skill.COOKING, 50);
		tick();
		frames(ALL_THERE);
		final List<String> tiles = worldTiles();
		state(GameState.LOADING);
		assertTrue(fake.registered.isEmpty());
		final int registers = fake.registers;
		frames(50);
		assertEquals("nothing while it loads", registers, fake.registers);
		newScene(16);
		state(GameState.LOGGED_IN);
		frames(1);
		assertEquals(tiles, worldTiles());
		frames(WHOLE_PARTY - 2 - ALL_THERE);
		assertFalse("no tick was counted while loading", fake.registered.isEmpty());
		frames(1);
		assertNothingLeft();

		// the new scene without that tile, one with it too close to the edge, and an instance
		for (final Runnable gone : Arrays.<Runnable>asList(() -> newScene(80), () -> newScene(48),
			() -> fake.instanced = true))
		{
			fresh();
			start();
			levelUp(Skill.COOKING, 50);
			tick();
			frames(ALL_THERE);
			state(GameState.LOADING);
			gone.run();
			state(GameState.LOGGED_IN);
			final int before = fake.registers;
			frames(ALL_THERE);
			assertEquals(before, fake.registers);
			assertNothingLeft();
		}
	}

	private void newScene(int tilesEast)
	{
		fake.baseX += tilesEast;
		fake.at = fake.at.plus(-tilesEast * Moves.TILE, 0);
	}

	private void assertStillThere(Map<RuneLiteObjectController, LocalPoint> stood)
	{
		assertEquals(stood.size(), fake.registered.size());
		for (final RuneLiteObjectController object : fake.registered)
		{
			assertEquals(stood.get(object), object.getLocation());
			assertEquals(0, object.getLevel());
		}
	}

	private List<String> worldTiles()
	{
		final List<String> tiles = new ArrayList<>();
		for (final RuneLiteObjectController object : fake.registered)
		{
			tiles.add((fake.baseX + object.getLocation().getSceneX()) + ","
				+ (fake.baseY + object.getLocation().getSceneY()));
		}
		tiles.sort(null);
		assertEquals(8, tiles.size());
		return tiles;
	}

	@Test
	public void e6_oneLook()
	{
		for (final Theme theme : new Theme[]{Theme.HUMAN_PARTY, Theme.ANIMAL_FARM})
		{
			final int firstWave = theme.special() == null ? 8 : 9;
			// 20 ms a frame all along; slow from the party's tick 60 on; slow only after the look
			final int[][] cases = {{Integer.MAX_VALUE, 24}, {60, firstWave}, {100, 24}};
			for (final int[] c : cases)
			{
				fresh();
				settings.theme = theme;
				fake.xp.put(Skill.FISHING, Experience.getXpForLevel(98));
				start();
				final long[] now = {0};
				plugin.clock = () -> now[0];
				timed(now, 10, 20);
				levelUp(Skill.FISHING, 99);
				tick();
				final Set<String> said = new HashSet<>();
				for (int t = 0; t < 300; t++)
				{
					timed(now, 1, t < c[0] ? 20 : 60);
					if (t % 25 == 0)
					{
						said.addAll(said());
					}
					if (t == 150 || t == 299)
					{
						assertEquals(theme + " slow from " + c[0] + " at " + t, c[1], bodies().size());
					}
				}
				said.addAll(saidToTheEnd());
				assertSaid("99 fishing", said);
				assertNothingLeft();
			}
		}
	}

	/** So many client ticks, each with one frame that took {@code millis}. */
	private void timed(long[] now, int count, int millis)
	{
		for (int i = 0; i < count; i++)
		{
			now[0] += millis * 1_000_000L;
			plugin.onBeforeRender(new BeforeRender());
			frames(1);
		}
	}

	/** A new client and new settings, for the next case of a test. */
	private void fresh()
	{
		fake = new FakeClient();
		settings = new Settings();
	}

	/** Builds the plugin as RuneLite does and starts it; the client thread runs a task at once. */
	private void start()
	{
		final ClientThread clientThread = mock(ClientThread.class);
		doAnswer(call ->
		{
			call.<Runnable>getArgument(0).run();
			return null;
		}).when(clientThread).invoke(any(Runnable.class));
		final ClientToolbar toolbar = mock(ClientToolbar.class);
		final OverlayManager overlays = mock(OverlayManager.class);
		plugin = new LevelUpPartyPlugin();
		Guice.createInjector(binder ->
		{
			binder.bind(ClientToolbar.class).toInstance(toolbar);
			binder.bind(ConfigManager.class).toInstance(mock(ConfigManager.class));
			binder.bind(Client.class).toInstance(fake.client);
			binder.bind(ClientThread.class).toInstance(clientThread);
			binder.bind(OverlayManager.class).toInstance(overlays);
			binder.bind(LevelUpPartyConfig.class).toInstance(settings);
		}).injectMembers(plugin);
		plugin.startUp();
		final ArgumentCaptor<Overlay> added = ArgumentCaptor.forClass(Overlay.class);
		verify(overlays).add(added.capture());
		overlay = added.getValue();
		final ArgumentCaptor<NavigationButton> button = ArgumentCaptor.forClass(NavigationButton.class);
		verify(toolbar).addNavigation(button.capture());
		panel = (LevelUpPartyPanel) button.getValue().getPanel();
	}

	private void state(GameState state)
	{
		fake.state = state;
		final GameStateChanged event = new GameStateChanged();
		event.setGameState(state);
		plugin.onGameStateChanged(event);
	}

	private void logIn()
	{
		state(GameState.LOGGING_IN);
		state(GameState.LOGGED_IN);
	}

	private void tick()
	{
		plugin.onGameTick(new GameTick());
	}

	private void frames(int count)
	{
		for (int i = 0; i < count; i++)
		{
			plugin.onClientTick(new ClientTick());
		}
	}

	private void report(Skill skill)
	{
		plugin.onStatChanged(new StatChanged(skill, fake.xp.getOrDefault(skill, 0), 1, 1));
	}

	private void levelUp(Skill skill, int level)
	{
		fake.xp.put(skill, Experience.getXpForLevel(level));
		report(skill);
	}

	/** A boss fight: its health bar is at the top of the screen. */
	private void boss()
	{
		fake.varbits.put(VarbitID.HPBAR_HUD_BOSS, 1);
		fake.varbits.put(VarbitID.HPBAR_HUD_BASEHP, 255);
		fake.barShown = true;
	}

	/** What the sidebar's pause button says. */
	private String pauseButton() throws Exception
	{
		final List<String> found = new ArrayList<>();
		SwingUtilities.invokeAndWait(() -> buttons(panel, found));
		found.retainAll(Arrays.asList("Pause until logout", "Resume parties"));
		assertEquals(found.toString(), 1, found.size());
		return found.get(0);
	}

	private static void buttons(Component component, List<String> found)
	{
		if (component instanceof AbstractButton)
		{
			found.add(((AbstractButton) component).getText());
		}
		if (component instanceof Container)
		{
			for (final Component child : ((Container) component).getComponents())
			{
				buttons(child, found);
			}
		}
	}

	private void hit(boolean onThePlayer)
	{
		final HitsplatApplied event = new HitsplatApplied();
		event.setActor(onThePlayer ? fake.player : mock(Actor.class));
		final Hitsplat hitsplat = mock(Hitsplat.class);
		when(hitsplat.isMine()).thenReturn(!onThePlayer);
		event.setHitsplat(hitsplat);
		plugin.onHitsplatApplied(event);
	}

	/** Puts {@code flag} on the four tiles beside the player. */
	private void shutIn(int flag)
	{
		final int x = FakeClient.HERE.getSceneX();
		final int y = FakeClient.HERE.getSceneY();
		fake.flags[x + 1][y] = flag;
		fake.flags[x - 1][y] = flag;
		fake.flags[x][y + 1] = flag;
		fake.flags[x][y - 1] = flag;
	}

	/** The models of the guests in the scene: not their smoke, not their capes' effects. */
	private List<Integer> bodies()
	{
		final List<Integer> ids = fake.scene();
		ids.removeIf(id -> id < FakeClient.modelOf(0));
		return ids;
	}

	private static Set<Integer> models(List<Guest> guests)
	{
		final Set<Integer> ids = new HashSet<>();
		for (final Guest guest : guests)
		{
			ids.add(FakeClient.modelOf(guest.npc()));
		}
		return ids;
	}

	private void assertNothingLeft()
	{
		assertTrue(fake.registered.isEmpty());
		assertEquals(fake.registers, fake.removes);
		assertTrue(said().isEmpty());
		assertEquals(java.util.Collections.emptyList(), fake.violations);
	}

	/** The game writes a name with hard spaces; the guests say it with plain ones. */
	@Test
	public void c9_theGuestsSayThePlayersName()
	{
		when(fake.player.getName()).thenReturn("Two\u00a0Hander");
		start();
		plugin.throwParty(false);
		final Set<String> said = saidToTheEnd();
		assertSaid("Two Hander", said);
	}

	/** The lines drawn over heads now. */
	private Set<String> said()
	{
		final BufferedImage picture = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
		final Graphics2D real = picture.createGraphics();
		final FontMetrics metrics = real.getFontMetrics(FontManager.getRunescapeBoldFont());
		real.dispose();
		final Set<String> drawn = new HashSet<>();
		final Graphics2D graphics = mock(Graphics2D.class);
		when(graphics.getFontMetrics()).thenReturn(metrics);
		doAnswer(call ->
		{
			drawn.add(new String(call.<char[]>getArgument(0)));
			return null;
		}).when(graphics).drawChars(any(char[].class), anyInt(), anyInt(), anyInt(), anyInt());
		overlay.render(graphics);
		return drawn;
	}

	/** Everything said from now until the party is over. */
	private Set<String> saidToTheEnd()
	{
		final Set<String> all = new HashSet<>();
		// a huge party lasts 750 ticks
		for (int t = 0; t < 850; t += 25)
		{
			frames(25);
			all.addAll(said());
		}
		return all;
	}

	/** The level and the skill the party was for: any that can be gained, but no 99. */
	private static String assertExample(Set<String> said)
	{
		final String last = said.stream().filter(line -> line.matches("Congrats on \\d+ \\w+!")).findFirst()
			.orElseThrow(() -> new AssertionError("no level in " + said));
		final int level = Integer.parseInt(last.replaceAll("\\D", ""));
		assertTrue(last, level >= 2 && level <= 98);
		return last;
	}

	private static void assertSaid(String words, Set<String> said)
	{
		assertTrue(words + " in " + said,
			said.stream().anyMatch(line -> line.toLowerCase().contains(words.toLowerCase())));
	}

	/** The sidebar's grey line. */
	private String line() throws Exception
	{
		final List<String> found = new ArrayList<>();
		SwingUtilities.invokeAndWait(() -> read(panel, found));
		assertEquals("grey lines: " + found, 1, found.size());
		return found.get(0);
	}

	private static void read(Component component, List<String> found)
	{
		if (component instanceof JLabel)
		{
			final String text = ((JLabel) component).getText();
			GREY_LINES.stream().filter(line -> text != null && text.contains(line)).forEach(found::add);
		}
		if (component instanceof Container)
		{
			for (final Component child : ((Container) component).getComponents())
			{
				read(child, found);
			}
		}
	}

	private static List<String> greyLines()
	{
		final List<String> lines = new ArrayList<>();
		for (final Verdict verdict : Verdict.values())
		{
			lines.add(verdict.words());
		}
		lines.add(Verdict.PARTY_ON);
		lines.add(Verdict.PICKED_LEVELS);
		return lines;
	}
}

package com.levelupparty;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import net.runelite.api.RuneLiteObjectController;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.gameval.AnimationID;
import net.runelite.api.gameval.NpcID;
import org.junit.Test;

/** A party on a stand-in client: who comes, when, what is in the scene and what is gone again. */
public class PartyStageTest
{
	private static final int[] HUMANS = {NpcID.MONKADVENTURERPG, NpcID.WIZARD_FRUMSCONE,
		NpcID.W_ARDOUNGECITIZENLADY1, NpcID.JAIL_THIEF, NpcID.MISC_BANKER, NpcID.AVAN_FITZHARMON_MAN,
		NpcID.CHAOSMONK1, NpcID.DSKIN_W_ARDOUNGECITIZEN2};

	private final FakeClient fake = new FakeClient();
	private final SpeechOverlay speech = new SpeechOverlay(fake.client);
	private final PartyStage stage = new PartyStage(fake.client, new ModelShop(fake.client), speech);
	private int ticked;

	private static Role role(int number, int arrives, CapeEmote cape)
	{
		final Guest guest = Guest.of(HUMANS[number], "Guest " + number, AnimationID.HUMAN_READY, null);
		return new Role(guest, number, arrives, Move.of(AnimationID.EMOTE_DANCE_SCOTTISH), 0, cape, cape != null,
			(number - 4) * 256, 320, false);
	}

	private void open(List<Role> roles, List<SpokenLine> lines, int length)
	{
		stage.open(roles, lines, FakeClient.HERE, 0, length);
		ticked = 0;
	}

	/** Ticks until the party's tick {@code t} has been played. */
	private void play(int t)
	{
		while (ticked <= t)
		{
			stage.tick(FakeClient.HERE);
			ticked++;
		}
	}

	private static List<Role> eight()
	{
		final List<Role> roles = new ArrayList<>();
		for (int i = 0; i < HUMANS.length; i++)
		{
			roles.add(role(i, i * 4, null));
		}
		return roles;
	}

	@Test
	public void t30_aModelThatNeverComesLeavesOnlyThatGuestOut()
	{
		final int bad = FakeClient.modelOf(HUMANS[3]);
		fake.missing.add(bad);
		open(eight(), Collections.emptyList(), 500);
		play(100);
		assertEquals(7, fake.scene().stream().filter(id -> id != FakeClient.PUFF_MODEL).count());
		assertFalse(fake.scene().contains(bad));
		play(300);
		assertEquals(7, fake.registered.size());
		play(547);
		assertFalse(stage.isOpen());
		assertTrue(fake.registered.isEmpty());
		// seven bodies and two puffs for each
		assertEquals(21, fake.registers);
		assertEquals(fake.registers, fake.removes);
		assertEquals(Collections.emptyList(), fake.violations);
	}

	@Test
	public void t30_aModelThatComesAtTheFifthAskingAppears()
	{
		final int slow = FakeClient.modelOf(HUMANS[0]);
		fake.late.put(slow, 4);
		open(Collections.singletonList(role(0, 0, null)), Collections.emptyList(), 300);
		play(3);
		assertTrue(fake.registered.isEmpty());
		play(4);
		assertEquals(Collections.singletonList(FakeClient.PUFF_MODEL), fake.scene());
		play(4 + Role.SEEN_AFTER);
		assertEquals(Arrays.asList(FakeClient.PUFF_MODEL, slow), fake.scene());
	}

	/** A theme clicked and a party thrown at once: a guest costs a whole frame, so no tick may build them all. */
	@Test
	public void b15_guestsNotLoadedAheadAreBuiltOneAtATime()
	{
		open(eight(), Collections.emptyList(), 500);
		for (int t = 0; t < 40; t++)
		{
			play(t);
			assertEquals("built by tick " + t, Math.min(8, t / 4 + 1), fake.merges);
		}
	}

	@Test
	public void t31_nothingIsLoadedOrRegisteredFromInsideAnObject()
	{
		final CapeEmote[] capes = CapeEmote.values();
		final List<Role> roles = new ArrayList<>();
		final List<SpokenLine> lines = new ArrayList<>();
		for (int i = 0; i < HUMANS.length; i++)
		{
			roles.add(role(i, i * 2, capes[i]));
			lines.add(new SpokenLine(i, "Gz!", TextFx.YELLOW, 25 + i * 25));
		}
		open(roles, lines, 750);
		int driven = 0;
		for (int t = 0; t <= 797; t++)
		{
			play(t);
			fake.inside = true;
			for (final RuneLiteObjectController object : new ArrayList<>(fake.registered))
			{
				object.tick(1);
				object.getModel();
				driven++;
			}
			fake.inside = false;
		}
		assertEquals(Collections.emptyList(), fake.violations);
		assertTrue("objects were driven: " + driven, driven > 8 * 600);
		assertFalse(stage.isOpen());
		assertEquals(fake.registers, fake.removes);
	}

	@Test
	public void b1_oneGuestsWholeStay()
	{
		final int body = FakeClient.modelOf(HUMANS[0]);
		final int puff = FakeClient.PUFF_MODEL;
		open(Collections.singletonList(role(0, 8, null)), Collections.emptyList(), 300);
		play(7);
		assertEquals(Collections.emptyList(), fake.scene());
		play(8);
		assertEquals(Collections.singletonList(puff), fake.scene());
		play(38);
		assertEquals(Collections.singletonList(puff), fake.scene());
		play(39);
		assertEquals(Arrays.asList(puff, body), fake.scene());
		play(54);
		assertEquals(Arrays.asList(puff, body), fake.scene());
		play(55);
		assertEquals(Collections.singletonList(body), fake.scene());
		play(299);
		assertEquals(Collections.singletonList(body), fake.scene());
		play(300);
		assertEquals(Arrays.asList(body, puff), fake.scene());
		play(330);
		assertEquals(Arrays.asList(body, puff), fake.scene());
		play(331);
		assertEquals(Collections.singletonList(puff), fake.scene());
		play(346);
		assertEquals(Collections.singletonList(puff), fake.scene());
		assertTrue(stage.isOpen());
		play(347);
		assertEquals(Collections.emptyList(), fake.scene());
		assertFalse(stage.isOpen());
		assertEquals(3, fake.registers);
		assertEquals(3, fake.removes);
	}

	@Test
	public void b2_aCapeGuest()
	{
		final CapeEmote cape = CapeEmote.values()[0];
		final int[] ten = new int[10];
		final int[] six = new int[6];
		Arrays.fill(ten, 10);
		Arrays.fill(six, 10);
		fake.lengths.put(cape.emote(), ten);
		fake.lengths.put(cape.effectAnimation(), six);
		final int body = FakeClient.modelOf(HUMANS[0]);
		open(Collections.singletonList(role(0, 0, cape)), Collections.emptyList(), 600);
		play(39);
		assertEquals(Arrays.asList(FakeClient.PUFF_MODEL, body), fake.scene());
		assertShows(1, AnimationID.HUMAN_READY, -1);
		play(40);
		assertEquals(Arrays.asList(FakeClient.PUFF_MODEL, body, cape.effectModel()), fake.scene());
		assertShows(1, cape.emote(), 0);
		assertShows(2, cape.effectAnimation(), 0);
		play(47);
		play(115);
		assertEquals(Arrays.asList(body, cape.effectModel()), fake.scene());
		assertShows(0, cape.emote(), 7);
		assertShows(1, cape.effectAnimation(), 5);
		play(139);
		assertShows(0, cape.emote(), 9);
		assertShows(1, cape.effectAnimation(), 5);
		play(140);
		assertShows(0, cape.emote(), 0);
		assertShows(1, cape.effectAnimation(), 0);
	}

	@Test
	public void e5_turnedAway()
	{
		final List<Role> roles = new ArrayList<>();
		for (int i = 0; i < 8; i++)
		{
			roles.add(role(i, i < 4 ? i * 4 : 86 + (i - 4) * 2, null));
		}
		open(roles, Collections.emptyList(), 300);
		play(Role.LOOK);
		assertEquals(Role.LOOK, stage.at());
		stage.turnAway();
		play(299);
		final List<Integer> firstWave = new ArrayList<>();
		for (int i = 0; i < 4; i++)
		{
			firstWave.add(FakeClient.modelOf(HUMANS[i]));
		}
		assertEquals(firstWave, fake.scene());
		play(300);
		assertEquals(4, fake.scene().stream().filter(id -> id == FakeClient.PUFF_MODEL).count());
		play(347);
		assertFalse(stage.isOpen());
		assertTrue(fake.registered.isEmpty());
		// a body and two puffs for each of the first wave
		assertEquals(12, fake.registers);
		assertEquals(fake.registers, fake.removes);
		assertEquals(Collections.emptyList(), fake.violations);
	}

	@Test
	public void b6_clearTakesEverythingOffAtOnce()
	{
		for (final int at : new int[]{5, 25, 60, 310})
		{
			final List<SpokenLine> lines = Collections.singletonList(new SpokenLine(0, "Gz!", TextFx.YELLOW, 25));
			open(Collections.singletonList(role(0, 0, null)), lines, 300);
			play(at);
			assertFalse("something was there at " + at, fake.registered.isEmpty());
			stage.clear();
			assertTrue("left at " + at, fake.registered.isEmpty());
			assertFalse(stage.isOpen());
			assertEquals(fake.registers, fake.removes);
			assertTrue("text left at " + at, blank());
			stage.tick(FakeClient.HERE);
			assertTrue(fake.registered.isEmpty());
		}
		assertEquals(Collections.emptyList(), fake.violations);
	}

	/** The party stays where the level happened, also when a new area loads. */
	@Test
	public void b12_aSceneLoadedAgainHasTheSameParty()
	{
		final CapeEmote cape = CapeEmote.values()[0];
		final int body = FakeClient.modelOf(HUMANS[0]);
		final List<SpokenLine> lines = Collections.singletonList(new SpokenLine(0, "Gz!", TextFx.YELLOW, 60));
		open(Collections.singletonList(role(0, 0, cape)), lines, 300);
		play(100);
		assertEquals(Arrays.asList(body, cape.effectModel()), fake.scene());
		assertFalse(blank());
		final LocalPoint before = fake.registered.get(0).getLocation();

		stage.hide();
		assertTrue(fake.registered.isEmpty());
		assertTrue(stage.isOpen());
		assertTrue("no text without its guest", blank());

		// the scene begins sixteen tiles further south now
		stage.standBy(FakeClient.HERE.plus(0, 16 * Moves.TILE));
		assertTrue("nothing before the next tick", fake.registered.isEmpty());
		play(101);
		assertEquals(Arrays.asList(body, cape.effectModel()), fake.scene());
		for (final RuneLiteObjectController object : fake.registered)
		{
			assertEquals(before.plus(0, 16 * Moves.TILE), object.getLocation());
		}
		assertFalse(blank());
		play(347);
		assertFalse("it ends when it would have ended", stage.isOpen());
		assertTrue(fake.registered.isEmpty());
		assertEquals(fake.registers, fake.removes);
		assertEquals(Collections.emptyList(), fake.violations);
	}

	@Test
	public void b14_noTextFarFromThePlayer()
	{
		open(Collections.singletonList(role(4, 0, null)),
			Collections.singletonList(new SpokenLine(0, "Gz!", TextFx.YELLOW, 40)), 500);
		play(50);
		assertFalse(blank());
		final LocalPoint guest = fake.registered.get(0).getLocation();
		stage.tick(guest.plus(0, -25 * Moves.TILE));
		assertFalse("25 tiles away", blank());
		stage.tick(guest.plus(0, -26 * Moves.TILE));
		assertTrue("26 tiles away", blank());
		assertEquals("the guest is still there", 1, fake.registered.size());
		stage.tick(FakeClient.HERE);
		assertFalse("back again", blank());
	}

	private void assertShows(int place, int animation, int frame)
	{
		fake.registered.get(place).getModel();
		assertEquals(animation, fake.shownAnimation);
		if (frame >= 0)
		{
			assertEquals(frame, fake.shownFrame);
		}
	}

	private boolean blank()
	{
		final BufferedImage picture = new BufferedImage(765, 503, BufferedImage.TYPE_INT_ARGB);
		final Graphics2D graphics = picture.createGraphics();
		speech.render(graphics);
		graphics.dispose();
		return Arrays.stream(picture.getRGB(0, 0, 765, 503, null, 0, 765)).allMatch(pixel -> pixel == 0);
	}
}

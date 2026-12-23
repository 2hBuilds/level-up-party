package com.levelupparty;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyShort;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import net.runelite.api.Animation;
import net.runelite.api.Client;
import net.runelite.api.Model;
import net.runelite.api.ModelData;
import net.runelite.api.NPCComposition;
import net.runelite.api.gameval.AnimationID;
import net.runelite.api.gameval.NpcID;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InOrder;

/** How a model is built and kept. */
public class ModelShopTest
{
	private final Client client = mock(Client.class);
	private final NPCComposition npc = mock(NPCComposition.class);
	private final ModelData loaded = mock(ModelData.class);
	private final ModelData coloured = mock(ModelData.class);
	private final ModelData shaped = mock(ModelData.class);
	/** What a model of its own, like the smoke's, is before and after its points are cloned. */
	private final ModelData shared = mock(ModelData.class);
	private final ModelData cloned = mock(ModelData.class);
	private final Model model = mock(Model.class);
	private final ModelShop shop = new ModelShop(client);

	@Before
	public void theNpc()
	{
		when(npc.getModels()).thenReturn(new int[]{1, 2});
		when(npc.getWidthScale()).thenReturn(110);
		when(npc.getHeightScale()).thenReturn(110);
		when(npc.getColorToReplace()).thenReturn(new short[]{5});
		when(npc.getColorToReplaceWith()).thenReturn(new short[]{9});
		when(client.getNpcDefinition(anyInt())).thenReturn(npc);
		when(client.loadModelData(anyInt())).thenReturn(shared);
		when(shared.cloneVertices()).thenReturn(cloned);
		when(cloned.light(anyInt(), anyInt(), anyInt(), anyInt(), anyInt())).thenReturn(model);
		when(client.mergeModels(any(ModelData[].class), anyInt())).thenReturn(loaded);
		when(loaded.cloneColors()).thenReturn(coloured);
		when(coloured.cloneVertices()).thenReturn(shaped);
		when(shaped.light(anyInt(), anyInt(), anyInt(), anyInt(), anyInt())).thenReturn(model);
		when(model.getModelHeight()).thenReturn(230);
	}

	private static Guest guest(int id)
	{
		return Guest.of(id, "Guest", AnimationID.HUMAN_READY, null);
	}

	@Test
	public void b3_clonedBeforeItIsChangedAndScaledAndLitExactly()
	{
		final ModelShop.Figure figure = shop.guest(guest(NpcID.GHOST).sized(150).lit(15, 0));
		assertSame(model, figure.model);
		assertEquals(230, figure.height);
		final InOrder order = inOrder(loaded, coloured, shaped, model);
		order.verify(loaded).cloneColors();
		order.verify(coloured).recolor((short) 5, (short) 9);
		order.verify(coloured).cloneVertices();
		order.verify(shaped).scale(165, 165, 165);
		order.verify(shaped).light(79, 850, -30, -50, -30);
		order.verify(model).calculateBoundsCylinder();
		verify(loaded, never()).recolor(anyShort(), anyShort());
		verify(npc, never()).transform();
	}

	@Test
	public void b7_theSmokeIsMadeToTheGuestsSize()
	{
		// height, reach and tiles of the guest; then the smoke's width, height and how high it stands
		final int[][] cases = {
			// a monk: a little narrower than the puff itself
			{196, 40, 1, 113, 132, 82},
			// a duck: never lower than two fifths
			{31, 45, 1, 128, 51, 31},
			// a penguin: never narrower than three quarters
			{94, 26, 1, 96, 63, 39},
			// a goblin with a spear: the spear makes the smoke no wider than one and a half
			{148, 154, 1, 192, 99, 61},
			// the cow, two tiles; General Graardor, four
			{150, 125, 2, 355, 101, 63},
			{483, 226, 4, 642, 325, 203},
			// nobody gets a puff higher than this
			{900, 226, 4, 642, 333, 208}};
		for (final int[] c : cases)
		{
			when(model.getModelHeight()).thenReturn(c[0]);
			when(model.getXYZMag()).thenReturn(c[1]);
			when(npc.getSize()).thenReturn(c[2]);
			shop.forget();
			final ModelShop.Figure figure = shop.guest(guest(NpcID.GHOST));
			assertEquals(0, figure.lift);
			clearInvocations(cloned);
			final ModelShop.Figure puff = shop.puff(figure);
			verify(cloned).scale(c[3], c[4], c[3]);
			verify(cloned).light(64, 850, -30, -50, -30);
			assertEquals(c[5], puff.lift);
			assertSame("made once", puff, shop.puff(figure));
			verify(cloned, times(1)).scale(anyInt(), anyInt(), anyInt());
		}
		verify(shared, never()).scale(anyInt(), anyInt(), anyInt());

		shop.forget();
		final ModelShop.Figure figure = shop.guest(guest(NpcID.GHOST));
		when(client.loadModelData(anyInt())).thenReturn(null);
		assertNull("not there yet", shop.puff(figure));
	}

	@Test
	public void b4_oneSmallStepACallNothingTwice()
	{
		shop.prepare(Arrays.asList(guest(NpcID.GHOST), guest(NpcID.COW), guest(NpcID.GHOST), guest(NpcID.CHICKEN)));
		verify(client, never()).getNpcDefinition(anyInt());
		final int[] steps = {0};
		// the guests' parts are models 1 and 2
		when(client.loadModelData(anyInt())).thenAnswer(call ->
		{
			steps[0] += call.<Integer>getArgument(0) <= 2 ? 1 : 0;
			return shared;
		});
		when(client.mergeModels(any(ModelData[].class), anyInt())).thenAnswer(call ->
		{
			steps[0]++;
			return loaded;
		});
		for (int calls = 0; calls < 40; calls++)
		{
			final int before = steps[0];
			shop.prepareNext();
			assertTrue("a part or a whole model at a time", steps[0] - before <= 1);
		}
		assertEquals("three guests of two parts, each put together once", 3 * 3, steps[0]);

		clearInvocations(client);
		final ModelShop.Figure kept = shop.guest(guest(NpcID.COW));
		assertSame(kept, shop.guest(guest(NpcID.COW)));
		verify(client, never()).mergeModels(any(ModelData[].class), anyInt());
		shop.forget();
		final ModelShop.Figure again = shop.guest(guest(NpcID.COW));
		assertNotSame(kept, again);
		verify(client, times(1)).mergeModels(any(ModelData[].class), anyInt());

		when(client.getNpcDefinition(NpcID.PIG_1)).thenReturn(null, npc);
		assertNull(shop.guest(guest(NpcID.PIG_1)));
		assertNotNull(shop.guest(guest(NpcID.PIG_1)));
	}

	@Test
	public void b13_theSmokeAndTheDancesAreReadAhead()
	{
		final Animation animation = mock(Animation.class);
		when(animation.getFrameLengths()).thenReturn(new int[]{4, 4});
		when(client.loadAnimation(anyInt())).thenReturn(animation);
		shop.prepare(Arrays.asList(guest(NpcID.MONKADVENTURERPG), guest(NpcID.JAIL_THIEF)),
			AnimationID.EMOTE_DANCE, AnimationID.EMOTE_CHEER);
		final int[][] asked = {
			// two parts, the model, its smoke, its stand
			{}, {}, {}, {AnimationID.SMOKEPUFF}, {AnimationID.HUMAN_READY},
			// the second guest does and leaves the same
			{}, {}, {}, {}, {},
			{AnimationID.EMOTE_DANCE},
			{AnimationID.EMOTE_CHEER},
			{}};
		int all = 0;
		for (final int[] now : asked)
		{
			shop.prepareNext();
			all += now.length;
			for (final int id : now)
			{
				verify(client).loadAnimation(id);
			}
			verify(client, times(all)).loadAnimation(anyInt());
		}
		// the second guest's own stand is read again on its own model, which loads nothing
		verify(client, times(all + 1)).applyTransformations(any(), any(), anyInt(), any(), anyInt());

		shop.prepare(Arrays.asList(guest(NpcID.JAIL_THIEF)), AnimationID.EMOTE_DANCE);
		shop.prepareNext();
		verify(client, times(all)).loadAnimation(anyInt());
	}
}

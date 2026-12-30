package com.levelupparty;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.runelite.api.Animation;
import net.runelite.api.Client;
import net.runelite.api.CollisionData;
import net.runelite.api.GameState;
import net.runelite.api.Model;
import net.runelite.api.ModelData;
import net.runelite.api.NPCComposition;
import net.runelite.api.Player;
import net.runelite.api.RuneLiteObjectController;
import net.runelite.api.Skill;
import net.runelite.api.WorldType;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;

/**
 * A stand-in client for the party's tests: every model and animation is there unless a test says otherwise, the camera
 * stands eight tiles south of the player and looks north.
 */
final class FakeClient
{
	static final int PUFF_MODEL = 3076;
	/** The player's tile is the middle of the scene. */
	static final LocalPoint HERE = new LocalPoint(52 * 128 + 64, 52 * 128 + 64);
	static final int HEIGHT = 200;

	final Client client = mock(Client.class, withSettings().stubOnly());
	/** How many models have been put together from their parts. */
	int merges;
	final WorldView view = mock(WorldView.class, withSettings().stubOnly());
	final Player player = mock(Player.class, withSettings().stubOnly());
	/** The player's world view while on a boat. */
	private final WorldView boat = mock(WorldView.class, withSettings().stubOnly());

	/** The client as a party's flow sees it; a test changes these as the game would. */
	GameState state = GameState.LOGGED_IN;
	final Map<Skill, Integer> xp = new EnumMap<>(Skill.class);
	final Map<Integer, Integer> varbits = new HashMap<>();
	final EnumSet<WorldType> worldTypes = EnumSet.noneOf(WorldType.class);
	/** The plane's collision flags: an open field. */
	final int[][] flags = new int[104][104];
	LocalPoint at = HERE;
	int baseX = 3200;
	int baseY = 3200;
	int plane;
	boolean instanced;
	/** The game's own health bar at the top of the screen is there. */
	boolean barShown;
	boolean onBoat;
	boolean noPlayer;
	/** Every model asked for, in order. */
	final List<Integer> asked = new ArrayList<>();

	/** Models that never arrive. */
	final Set<Integer> missing = new HashSet<>();
	/** Models that arrive only after this many askings. */
	final Map<Integer, Integer> late = new HashMap<>();
	/** Frame lengths by animation id; three frames of four ticks for the others. */
	final Map<Integer, int[]> lengths = new HashMap<>();
	/** The objects in the scene now. */
	final List<RuneLiteObjectController> registered = new ArrayList<>();
	int registers;
	int removes;
	/** True while a test drives an object's own methods; anything done then that must not be goes into the list. */
	boolean inside;
	final List<String> violations = new ArrayList<>();
	/** What the last applyTransformations was asked for. */
	int shownAnimation;
	int shownFrame;

	private final Map<Model, Integer> modelIds = new IdentityHashMap<>();
	private final Map<Integer, ModelData> datas = new HashMap<>();
	private final Map<Integer, Animation> animations = new HashMap<>();

	FakeClient()
	{
		when(view.getSizeX()).thenReturn(104);
		when(view.getSizeY()).thenReturn(104);
		when(view.getTileSettings()).thenReturn(new byte[4][104][104]);
		when(view.getTileHeights()).thenReturn(new int[4][105][105]);
		when(view.isTopLevel()).thenReturn(true);
		when(view.isInstance()).thenAnswer(call -> instanced);
		when(view.getPlane()).thenAnswer(call -> plane);
		when(view.getBaseX()).thenAnswer(call -> baseX);
		when(view.getBaseY()).thenAnswer(call -> baseY);
		final CollisionData ground = mock(CollisionData.class, withSettings().stubOnly());
		when(ground.getFlags()).thenReturn(flags);
		when(view.getCollisionMaps()).thenReturn(new CollisionData[]{ground, ground, ground, ground});
		when(player.getLocalLocation()).thenAnswer(call -> at);
		when(player.getWorldView()).thenAnswer(call -> onBoat ? boat : view);

		when(client.getGameState()).thenAnswer(call -> state);
		when(client.getLocalPlayer()).thenAnswer(call -> noPlayer ? null : player);
		when(client.getSkillExperience(any(Skill.class))).thenAnswer(call -> xp.getOrDefault(call.getArgument(0), 0));
		when(client.getVarbitValue(anyInt())).thenAnswer(call -> varbits.getOrDefault(call.getArgument(0), 0));
		when(client.getWorldType()).thenAnswer(call -> worldTypes.clone());
		when(client.getWorldView(anyInt())).thenReturn(view);
		when(client.getTopLevelWorldView()).thenReturn(view);
		final Widget bar = mock(Widget.class, withSettings().stubOnly());
		when(bar.isHidden()).thenAnswer(call -> !barShown);
		when(client.getWidget(InterfaceID.HpbarHud.HP)).thenReturn(bar);
		when(client.getCameraX()).thenReturn(HERE.getX());
		when(client.getCameraY()).thenReturn(HERE.getY() - 1024);
		when(client.getCameraZ()).thenReturn(-300);
		// the same camera again, for when a GPU plugin is on
		when(client.getCameraFpX()).thenReturn((float) HERE.getX());
		when(client.getCameraFpY()).thenReturn(HERE.getY() - 1024f);
		when(client.getCameraFpZ()).thenReturn(-300f);
		when(client.getScale()).thenReturn(512);
		when(client.getViewportWidth()).thenReturn(765);
		when(client.getViewportHeight()).thenReturn(503);

		when(client.getNpcDefinition(anyInt())).thenAnswer(call ->
		{
			forbid("getNpcDefinition");
			return npc(call.getArgument(0));
		});
		when(client.loadModelData(anyInt())).thenAnswer(call ->
		{
			forbid("loadModelData");
			final int id = call.getArgument(0);
			asked.add(id);
			final int left = late.getOrDefault(id, 0);
			if (left > 0)
			{
				late.put(id, left - 1);
				return null;
			}
			return missing.contains(id) ? null : data(id);
		});
		when(client.mergeModels(any(ModelData[].class), anyInt())).thenAnswer(call ->
		{
			forbid("mergeModels");
			merges++;
			return ((ModelData[]) call.getArgument(0))[0];
		});
		when(client.loadAnimation(anyInt())).thenAnswer(call ->
		{
			forbid("loadAnimation");
			return animation(call.getArgument(0));
		});
		when(client.applyTransformations(any(), any(), anyInt(), any(), anyInt())).thenAnswer(call ->
		{
			shownAnimation = ((Animation) call.getArgument(1)).getId();
			shownFrame = call.getArgument(2);
			return call.getArgument(0);
		});
		org.mockito.Mockito.doAnswer(call ->
		{
			forbid("register");
			registers++;
			registered.add(call.getArgument(0));
			return null;
		}).when(client).registerRuneLiteObject(any());
		org.mockito.Mockito.doAnswer(call ->
		{
			forbid("remove");
			removes++;
			if (!registered.remove(call.<RuneLiteObjectController>getArgument(0)))
			{
				violations.add("removed what was not there");
			}
			return null;
		}).when(client).removeRuneLiteObject(any());
	}

	/** The model id an NPC of this id is made of. */
	static int modelOf(int npc)
	{
		return 100_000 + npc;
	}

	/** The model id a registered object shows. */
	int idOf(RuneLiteObjectController object)
	{
		inside = false;
		return modelIds.getOrDefault(object.getModel(), -1);
	}

	/** The model ids of everything in the scene, in the order it came. */
	List<Integer> scene()
	{
		final List<Integer> ids = new ArrayList<>();
		for (final RuneLiteObjectController object : registered)
		{
			ids.add(idOf(object));
		}
		return ids;
	}

	private void forbid(String what)
	{
		if (inside)
		{
			violations.add(what);
		}
	}

	private static NPCComposition npc(int id)
	{
		final NPCComposition npc = mock(NPCComposition.class, withSettings().stubOnly());
		when(npc.getModels()).thenReturn(new int[]{modelOf(id)});
		when(npc.getWidthScale()).thenReturn(128);
		when(npc.getHeightScale()).thenReturn(128);
		return npc;
	}

	private ModelData data(int id)
	{
		return datas.computeIfAbsent(id, key ->
		{
			final Model model = mock(Model.class, withSettings().stubOnly());
			when(model.getModelHeight()).thenReturn(HEIGHT);
			when(model.getFaceCount()).thenReturn(500);
			modelIds.put(model, key);
			final ModelData data = mock(ModelData.class, withSettings().stubOnly());
			when(data.cloneColors()).thenReturn(data);
			when(data.cloneVertices()).thenReturn(data);
			when(data.light(anyInt(), anyInt(), anyInt(), anyInt(), anyInt())).thenReturn(model);
			return data;
		});
	}

	private Animation animation(int id)
	{
		return animations.computeIfAbsent(id, key ->
		{
			final Animation animation = mock(Animation.class, withSettings().stubOnly());
			when(animation.getId()).thenReturn(key);
			when(animation.getFrameLengths()).thenAnswer(call -> lengths.getOrDefault(key, new int[]{4, 4, 4}));
			return animation;
		});
	}
}

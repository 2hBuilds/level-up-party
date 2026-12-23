package com.levelupparty;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.runelite.api.Animation;
import net.runelite.api.Client;
import net.runelite.api.Model;
import net.runelite.api.ModelData;
import net.runelite.api.NPCComposition;
import net.runelite.api.gameval.AnimationID;

/**
 * Builds and keeps the models and animations of a party. Client thread only. A model still on its way is "not yet" (a
 * null), never an error: ask again later.
 */
final class ModelShop implements Weights
{
	/** A model ready to stand in the scene. */
	static final class Figure
	{
		final Model model;
		/** Its highest point above its own middle, and its farthest point from the line through that middle. */
		final int height;
		final int reach;
		/** How many tiles wide the NPC is. */
		final int tiles;
		/** How far above the ground its own middle stands: more than 0 only for smoke, which reaches below it. */
		final int lift;
		/** How many triangles it has. */
		private final int weight;

		private Figure(Model model, int tiles, int lift)
		{
			this.model = model;
			this.height = model.getModelHeight();
			this.reach = model.getXYZMag();
			this.tiles = tiles;
			this.lift = lift;
			this.weight = model.getFaceCount();
		}
	}

	/** An animation and how many ticks each of its frames lasts. */
	static final class Clip
	{
		final Animation animation;
		final int[] frameLengths;

		private Clip(Animation animation, int[] frameLengths)
		{
			this.animation = animation;
			this.frameLengths = frameLengths;
		}
	}

	/** A guest being built ahead of its party, and how far that has come. */
	private static final class Waiting
	{
		private final Guest guest;
		private int tries;
		private NPCComposition npc;
		/** The parts of its model, and how many of them are here. */
		private ModelData[] parts;
		private int here;
		/** The animations whose frames are still to be read; null until its smoke is made. */
		private ArrayDeque<Integer> moves;

		private Waiting(Guest guest)
		{
			this.guest = guest;
		}
	}

	/** The puff of smoke's model; RuneLite has no name for it. */
	private static final int PUFF_MODEL = 3076;
	/**
	 * A guest this tall and reaching this far gets the puff at its own size, the others a bigger or smaller one: as it
	 * is, the puff leaves half a cow and all of General Graardor in plain sight. A sword or a horn makes no puff wider
	 * than one and a half times the NPC's own tiles.
	 */
	private static final int PUFF_FITS_HEIGHT = 190;
	private static final int PUFF_FITS_REACH = 45;
	private static final int PUFF_NARROWEST = 96;
	private static final int PUFF_WIDEST_A_TILE = 192;
	private static final int PUFF_LOWEST = 51;
	private static final int PUFF_HIGHEST = 333;
	/** How far above the ground the middle of a puff at its own size stands. */
	private static final int PUFF_LIFT = 80;
	private static final int TRIES = 100;
	/** What a guest weighs while its model is not here yet: about the middle of them all. */
	private static final int USUAL_WEIGHT = 700;

	private final Client client;
	private final Map<Long, Figure> guests = new HashMap<>();
	/** The cape effects, by model id. */
	private final Map<Integer, Figure> effects = new HashMap<>();
	/** The smoke, by its size. */
	private final Map<Long, Figure> puffs = new HashMap<>();
	private final Map<Integer, Clip> clips = new HashMap<>();
	private final ArrayDeque<Waiting> queue = new ArrayDeque<>();
	/** Animations still to be read ahead, and who does them. */
	private final ArrayDeque<Integer> unread = new ArrayDeque<>();
	private Guest dancer;

	ModelShop(Client client)
	{
		this.client = client;
	}

	/**
	 * The guest's model at its size, or null while any part of it is missing. Choice: an NPC whose transform() answers
	 * nothing is "not yet" too.
	 */
	@Nullable
	Figure guest(Guest guest)
	{
		final Long key = key(guest);
		final Figure kept = guests.get(key);
		if (kept != null)
		{
			return kept;
		}
		final NPCComposition npc = npc(guest);
		if (npc == null)
		{
			return null;
		}
		final int[] ids = npc.getModels();
		final ModelData[] parts = new ModelData[ids.length];
		boolean missing = false;
		for (int i = 0; i < ids.length; i++)
		{
			// every part is asked for, so that they all arrive together
			parts[i] = client.loadModelData(ids[i]);
			missing |= parts[i] == null;
		}
		return missing ? null : assemble(guest, npc, parts);
	}

	/** The NPC as it is now, or null while it is not here or has no model. */
	@Nullable
	private NPCComposition npc(Guest guest)
	{
		NPCComposition npc = client.getNpcDefinition(guest.npc());
		if (npc != null && npc.getConfigs() != null)
		{
			npc = npc.transform();
		}
		return npc == null || npc.getModels() == null || npc.getModels().length == 0 ? null : npc;
	}

	/** Puts a guest's model together from its parts, in its colours and at its size, and keeps it. */
	@Nullable
	private Figure assemble(Guest guest, NPCComposition npc, ModelData[] parts)
	{
		ModelData data = client.mergeModels(parts, parts.length);
		if (data == null)
		{
			return null;
		}
		// the colours and points are shared with the live scene until cloned
		data = data.cloneColors();
		final short[] from = npc.getColorToReplace();
		final short[] to = npc.getColorToReplaceWith();
		if (from != null && to != null)
		{
			for (int i = 0; i < Math.min(from.length, to.length); i++)
			{
				data.recolor(from[i], to[i]);
			}
		}
		data = data.cloneVertices();
		final int width = npc.getWidthScale() * guest.size() / 100;
		data.scale(width, npc.getHeightScale() * guest.size() / 100, width);
		final Figure built = figure(data, 64 + guest.ambient(), 850 + guest.contrast(), Math.max(1, npc.getSize()), 0);
		if (built != null)
		{
			guests.put(key(guest), built);
		}
		return built;
	}

	/** The effect of a skill cape's emote, at its normal size with its own colours. */
	@Nullable
	Figure effect(CapeEmote cape)
	{
		final Figure kept = effects.get(cape.effectModel());
		if (kept != null)
		{
			return kept;
		}
		final ModelData data = client.loadModelData(cape.effectModel());
		final Figure built = data == null ? null : figure(data, 64 + cape.effectAmbient(), 850, 1, 0);
		if (built != null)
		{
			effects.put(cape.effectModel(), built);
		}
		return built;
	}

	@Override
	public int of(Guest guest)
	{
		final Figure kept = guests.get(key(guest));
		return kept == null ? USUAL_WEIGHT : kept.weight;
	}

	@Override
	public int of(CapeEmote cape)
	{
		final Figure effect = effect(cape);
		return effect == null ? USUAL_WEIGHT : effect.weight;
	}

	/** The puff of smoke this guest comes and goes in, made to its size. */
	@Nullable
	Figure puff(Figure guest)
	{
		final int width = Math.max(PUFF_NARROWEST,
			Math.min(PUFF_WIDEST_A_TILE * guest.tiles, guest.reach * 128 / PUFF_FITS_REACH));
		final int height = Math.max(PUFF_LOWEST, Math.min(PUFF_HIGHEST, guest.height * 128 / PUFF_FITS_HEIGHT));
		final Long key = ((long) width << 32) | height;
		final Figure kept = puffs.get(key);
		if (kept != null)
		{
			return kept;
		}
		ModelData data = client.loadModelData(PUFF_MODEL);
		if (data == null)
		{
			return null;
		}
		data = data.cloneVertices();
		data.scale(width, height, width);
		final Figure built = figure(data, 64, 850, 1, PUFF_LIFT * height / 128);
		if (built != null)
		{
			puffs.put(key, built);
		}
		return built;
	}

	@Nullable
	Clip clip(int animation)
	{
		final Clip kept = clips.get(animation);
		if (kept != null)
		{
			return kept;
		}
		final Animation loaded = client.loadAnimation(animation);
		if (loaded == null)
		{
			return null;
		}
		int[] lengths = loaded.getFrameLengths();
		if (lengths == null || lengths.length == 0)
		{
			lengths = new int[Math.max(1, loaded.getNumFrames())];
			Arrays.fill(lengths, 1);
		}
		final Clip built = new Clip(loaded, lengths);
		clips.put(animation, built);
		return built;
	}

	/**
	 * Queues the guests not built yet, then the animations the first of them may be asked to do besides its own; a new
	 * call replaces the queue.
	 */
	void prepare(Collection<Guest> wanted, int... dances)
	{
		queue.clear();
		unread.clear();
		dancer = null;
		for (final Guest guest : wanted)
		{
			dancer = dancer == null ? guest : dancer;
			if (!guests.containsKey(key(guest)))
			{
				queue.add(new Waiting(guest));
			}
		}
		for (final int animation : dances)
		{
			if (!clips.containsKey(animation))
			{
				unread.add(animation);
			}
		}
	}

	/**
	 * One small step of what {@link #prepare} queued, so that no frame of the game waits for a whole guest: one part of
	 * a model, a model put together, its smoke or the frames of one animation; after the guests the dances.
	 */
	void prepareNext()
	{
		final Waiting next = queue.peek();
		if (next != null)
		{
			step(next);
		}
		else if (!unread.isEmpty())
		{
			final int animation = unread.poll();
			final Figure figure = guest(dancer);
			if (figure != null)
			{
				read(figure, animation);
			}
		}
	}

	private void step(Waiting next)
	{
		final Figure figure = guests.get(key(next.guest));
		if (figure == null)
		{
			if (!build(next))
			{
				// still on its way: the others go first
				queue.poll();
				if (++next.tries < TRIES)
				{
					queue.add(next);
				}
			}
			return;
		}
		if (next.moves == null)
		{
			next.moves = moves(next.guest);
			final Figure puff = puff(figure);
			if (puff != null && !clips.containsKey(AnimationID.SMOKEPUFF))
			{
				read(puff, AnimationID.SMOKEPUFF);
			}
			return;
		}
		read(figure, next.moves.poll());
		if (next.moves.isEmpty())
		{
			queue.poll();
		}
	}

	/** One step nearer to the guest's model, or false while what the step needs is still on its way. */
	private boolean build(Waiting next)
	{
		if (next.npc == null)
		{
			next.npc = npc(next.guest);
			if (next.npc == null)
			{
				return false;
			}
			next.parts = new ModelData[next.npc.getModels().length];
		}
		if (next.here == next.parts.length)
		{
			return assemble(next.guest, next.npc, next.parts) != null;
		}
		final ModelData part = client.loadModelData(next.npc.getModels()[next.here]);
		if (part == null)
		{
			return false;
		}
		next.parts[next.here++] = part;
		return true;
	}

	/** Every animation this guest does by itself. */
	private static ArrayDeque<Integer> moves(Guest guest)
	{
		final ArrayDeque<Integer> moves = new ArrayDeque<>();
		moves.add(guest.stand());
		if (guest.move() != null)
		{
			for (final int animation : guest.move().animations())
			{
				moves.add(animation);
			}
		}
		return moves;
	}

	/** Drops everything, after a logout. */
	void forget()
	{
		guests.clear();
		effects.clear();
		puffs.clear();
		clips.clear();
		queue.clear();
		unread.clear();
	}

	private void read(Figure figure, int animation)
	{
		final Clip clip = clip(animation);
		if (clip != null)
		{
			client.applyTransformations(figure.model, clip.animation, 0, null, 0);
		}
	}

	@Nullable
	private static Figure figure(ModelData data, int ambient, int contrast, int tiles, int lift)
	{
		final Model model = data.light(ambient, contrast, -30, -50, -30);
		if (model == null)
		{
			return null;
		}
		model.calculateBoundsCylinder();
		return new Figure(model, tiles, lift);
	}

	private static Long key(Guest guest)
	{
		return ((long) guest.npc() << 32) | guest.size();
	}
}

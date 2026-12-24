package com.levelupparty;

import javax.annotation.Nullable;
import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.gameval.AnimationID;

/**
 * One {@link Role} at one party: its body, its cape effect and its smoke, all driven by the party's tick. Client thread
 * only; {@link PartyStage} is the one caller of {@link #tick} and {@link #clear}.
 */
final class Performer implements SpeechOverlay.Speaker
{
	private static final int PUFF_TICKS = 47;
	/** A guest whose model is not there this long after it should have come stays away. */
	private static final int PATIENCE = 100;
	/** Nobody comes this close to the party's end. */
	private static final int TOO_LATE = 60;
	private static final int STANDING_APART = 37;
	private static final int MOVES_APART = 13;
	/** The text of a guest farther from the player than this is not drawn: it would hang over nobody. */
	private static final int TEXT_REACH = 25 * Moves.TILE;

	private final Client client;
	private final ModelShop shop;
	private final Role role;
	private final int level;
	private final int length;

	/** Where it stands. */
	private LocalPoint point;
	private ModelShop.Figure figure;
	private ModelShop.Figure effectFigure;
	private GuestObject body;
	private GuestObject effect;
	private GuestObject smoke;
	private int smokeFrom;
	private int smokeLift;
	private ModelShop.Clip puffClip;
	/** The tick it came, or -1. */
	private int came = -1;
	private boolean away;
	private boolean near;
	private int lift;
	/** The clips of its move, and their frame lengths, once they are all there. */
	private ModelShop.Clip[] moveClips;
	private int[][] moveLengths;
	private int[][] standLengths;
	private ModelShop.Clip standClip;

	Performer(Client client, ModelShop shop, Role role, LocalPoint middle, int level, int length)
	{
		this.client = client;
		this.shop = shop;
		this.role = role;
		this.level = level;
		this.length = length;
		standBy(middle);
	}

	/** Takes its place beside the party's middle, told as the scene tells it now. */
	void standBy(LocalPoint middle)
	{
		point = middle.plus(role.east, role.north);
	}

	/** One client tick of the party; {@code player} is what the guest looks at. */
	void tick(int t, LocalPoint player)
	{
		if (came < 0 && !arrive(t))
		{
			return;
		}
		if (smoke != null && t >= smokeFrom + PUFF_TICKS)
		{
			client.removeRuneLiteObject(smoke);
			smoke = null;
		}
		if (t >= length + Role.SEEN_AFTER)
		{
			removeGuest();
		}

		boolean newSmoke = false;
		if (t == came || t == length)
		{
			final ModelShop.Figure puff = shop.puff(figure);
			if (puff != null)
			{
				smoke = new GuestObject(client, puff);
				smokeFrom = t;
				smokeLift = puff.lift;
				newSmoke = true;
			}
		}
		final boolean here = t >= came + Role.SEEN_AFTER && t < length + Role.SEEN_AFTER;
		final boolean newBody = here && body == null;
		if (newBody)
		{
			body = new GuestObject(client, figure);
		}
		final boolean newEffect = role.effect && body != null && effect == null && t >= Role.CAPES_START;
		if (newEffect)
		{
			effect = new GuestObject(client, effectFigure);
		}

		pose(t, player);

		if (newSmoke)
		{
			client.registerRuneLiteObject(smoke);
		}
		if (newBody)
		{
			client.registerRuneLiteObject(body);
		}
		if (newEffect)
		{
			client.registerRuneLiteObject(effect);
		}
	}

	/** A guest that has not begun to arrive never will. */
	void turnAway()
	{
		if (came < 0)
		{
			away = true;
		}
	}

	/** Everything of this guest off at once; the next tick brings the guest back, but no puff that had begun. */
	void hide()
	{
		if (smoke != null)
		{
			client.removeRuneLiteObject(smoke);
			smoke = null;
		}
		removeGuest();
	}

	/** Everything of this guest off at once, and it does not come back. */
	void clear()
	{
		hide();
		away = true;
		came = -1;
	}

	@Override
	public boolean isSeen()
	{
		return body != null && near;
	}

	@Override
	public LocalPoint point()
	{
		return point;
	}

	@Override
	public int level()
	{
		return level;
	}

	@Override
	public int top()
	{
		return figure == null ? lift : figure.height + lift;
	}

	@Override
	public int lift()
	{
		return lift;
	}

	private void removeGuest()
	{
		if (body != null)
		{
			client.removeRuneLiteObject(body);
			body = null;
		}
		if (effect != null)
		{
			client.removeRuneLiteObject(effect);
			effect = null;
		}
	}

	/**
	 * Asks for the models once a tick from the guest's own turn on: building one costs a whole frame, so guests not
	 * loaded ahead must not all be built at once. Choice: a guest waits for its cape effect's model as for its own.
	 */
	private boolean arrive(int t)
	{
		if (away || t < role.arrives)
		{
			return false;
		}
		if (figure == null)
		{
			figure = shop.guest(role.guest);
		}
		if (role.effect && effectFigure == null)
		{
			effectFigure = shop.effect(role.cape);
		}
		final boolean ready = figure != null && (!role.effect || effectFigure != null);
		if (ready && t < length - TOO_LATE)
		{
			came = t;
			return true;
		}
		away = t >= role.arrives + PATIENCE || t >= length - TOO_LATE;
		return false;
	}

	private void pose(int t, LocalPoint player)
	{
		near = point.distanceTo(player) <= TEXT_REACH;
		final int since = t - came + MOVES_APART * role.number;
		final boolean capeless = role.cape == null;
		lift = Math.max(capeless ? Moves.lift(role.move.extra(), since) : 0, Frenzy.jump(role, t, length));
		final int turn = capeless ? Moves.turn(role.move.extra(), since) : 0;
		final int facing = (Moves.facing(point.getX(), point.getY(), player.getX(), player.getY()) + turn) & 2047;
		if (smoke != null)
		{
			place(smoke, smokeLift, facing);
			showSmoke(t - smokeFrom);
		}
		if (body != null)
		{
			place(body, lift, facing);
		}
		if (effect != null)
		{
			place(effect, 0, facing);
		}
		if (body == null)
		{
			return;
		}
		if (capeless)
		{
			dance(t);
		}
		else if (t < Role.CAPES_START)
		{
			stand(t);
		}
		else
		{
			emote(t);
		}
	}

	private void place(GuestObject object, int up, int facing)
	{
		object.setLocation(point, level);
		// up is negative
		object.setZ(Perspective.getTileHeight(client, point, level) - up);
		object.setOrientation(facing);
	}

	private void showSmoke(int ticks)
	{
		if (puffClip == null)
		{
			puffClip = shop.clip(AnimationID.SMOKEPUFF);
		}
		if (puffClip != null)
		{
			smoke.show(puffClip.animation, Moves.heldFrame(puffClip.frameLengths, ticks));
		}
	}

	private void dance(int t)
	{
		if (moveClips == null && !loadMove())
		{
			body.show(null, 0);
			return;
		}
		final int at = Moves.frameAt(moveLengths, t + role.offset);
		body.show(moveClips[Moves.animationOf(at)].animation, Moves.frameOf(at));
	}

	private boolean loadMove()
	{
		final int[] animations = role.move.animations();
		final ModelShop.Clip[] clips = new ModelShop.Clip[animations.length];
		final int[][] lengths = new int[animations.length][];
		for (int i = 0; i < animations.length; i++)
		{
			clips[i] = shop.clip(animations[i]);
			if (clips[i] == null)
			{
				return false;
			}
			lengths[i] = clips[i].frameLengths;
		}
		moveClips = clips;
		moveLengths = lengths;
		return true;
	}

	private void stand(int t)
	{
		if (standClip == null)
		{
			standClip = shop.clip(role.guest.stand());
			standLengths = standClip == null ? null : new int[][]{standClip.frameLengths};
		}
		if (standClip == null)
		{
			body.show(null, 0);
			return;
		}
		body.show(standClip.animation,
			Moves.frameOf(Moves.frameAt(standLengths, t + role.number * STANDING_APART)));
	}

	/** The body and the effect loop at the emote's length, each holding its last frame, so they never drift apart. */
	private void emote(int t)
	{
		final ModelShop.Clip emote = shop.clip(role.cape.emote());
		if (emote == null)
		{
			body.show(null, 0);
			return;
		}
		final int e = Math.floorMod(t - Role.CAPES_START + role.offset,
			Math.max(1, Moves.length(emote.frameLengths)));
		body.show(emote.animation, Moves.heldFrame(emote.frameLengths, e));
		if (effect != null)
		{
			show(effect, shop.clip(role.cape.effectAnimation()), e);
		}
	}

	private static void show(GuestObject object, @Nullable ModelShop.Clip clip, int ticks)
	{
		if (clip != null)
		{
			object.show(clip.animation, Moves.heldFrame(clip.frameLengths, ticks));
		}
	}
}

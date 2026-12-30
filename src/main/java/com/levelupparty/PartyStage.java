package com.levelupparty;

import java.util.ArrayList;
import java.util.List;
import net.runelite.api.Client;
import net.runelite.api.coords.LocalPoint;

/**
 * Plays one party. Client thread only, and its own methods are the only place objects are registered and removed: never
 * from inside an object's tick.
 */
final class PartyStage
{
	/** The last puff of smoke lasts this long after the party's length. */
	private static final int LAST_PUFF = 47;

	private final Client client;
	private final ModelShop shop;
	private final SpeechOverlay speech;
	private final List<Performer> performers = new ArrayList<>();
	private int length;
	private int next;
	private boolean open;

	PartyStage(Client client, ModelShop shop, SpeechOverlay speech)
	{
		this.client = client;
		this.shop = shop;
		this.speech = speech;
	}

	/** A party begins; an open one is cleared first. A line's speaker is its guest's place in {@code roles}. */
	void open(List<Role> roles, List<SpokenLine> lines, LocalPoint middle, int level, int length)
	{
		clear();
		this.length = length;
		for (final Role role : roles)
		{
			performers.add(new Performer(client, shop, role, middle, level, length));
		}
		speech.open(lines, performers);
		next = 0;
		open = true;
	}

	/** One client tick; the first call is the party's tick 0. */
	void tick(LocalPoint player)
	{
		if (!open)
		{
			return;
		}
		final int t = next++;
		if (t >= length + LAST_PUFF)
		{
			clear();
			return;
		}
		for (final Performer performer : performers)
		{
			performer.tick(t, player);
		}
		speech.at(t);
	}

	/** The party's tick played last. */
	int at()
	{
		return next - 1;
	}

	/** Less than half of the party has been seen. */
	boolean hasHardlyBegun()
	{
		return at() < length / 2;
	}

	/** Whoever has not begun to arrive stays away for good. */
	void turnAway()
	{
		for (final Performer performer : performers)
		{
			performer.turnAway();
		}
	}

	boolean isOpen()
	{
		return open;
	}

	/** Everything off for as long as the scene is being loaded; the party stands still while it is not ticked. */
	void hide()
	{
		for (final Performer performer : performers)
		{
			performer.hide();
		}
	}

	/** The scene has been loaded again and the party's middle is there: the next tick puts everybody back round it. */
	void standBy(LocalPoint middle)
	{
		for (final Performer performer : performers)
		{
			performer.standBy(middle);
		}
	}

	/** Everything off at once, with no smoke and no text. */
	void clear()
	{
		for (final Performer performer : performers)
		{
			performer.clear();
		}
		performers.clear();
		speech.clear();
		open = false;
	}
}

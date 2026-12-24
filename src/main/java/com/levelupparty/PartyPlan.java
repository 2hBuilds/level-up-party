package com.levelupparty;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Who comes to a party, when, where each one stands and what it does. */
final class PartyPlan
{
	/** The most the player can ask for. */
	static final int MAX_GUESTS = 30;
	/**
	 * A party weighs at most so many triangles, its guests and their capes' effects together. Measured 2026-12-21 without
	 * the GPU plugin: 36,740 ran at 49 frames a second, 55,110 at 25.
	 */
	static final int HEAVIEST = 36_700;

	/** So many guests come at once, the special guest besides; the others come in a second wave. */
	private static final int FIRST_WAVE = 8;
	private static final int APART = 4;
	private static final int APART_WHEN_BIG = 2;
	/** How far into its own move each guest is than the one before. */
	private static final int OWN_MOVE_APART = 37;
	private static final int TICKS_A_SECOND = 50;
	private static final int BIG_AT_LEAST = 750;
	private static final int AFTER_THE_EMOTE = 10;

	private PartyPlan()
	{
	}

	/**
	 * The guests of one party, each one's number its place in the list. A guest with no tile does not come, and when the
	 * party would be too heavy those farthest out stay away. At a huge Human Party everybody comes and does the emote:
	 * there the effects are given out from the inside until the party is heavy enough.
	 *
	 * @param theme the theme already picked, never Surprise me
	 * @param dance the dance already picked, never Random
	 */
	static List<Role> roles(Celebration what, Theme theme, Dance dance, int wanted, Spots spots, int cameraYaw,
		Random random, Weights weights)
	{
		Guest special = null;
		Spots.Tile stage = null;
		if (what.big && theme.special() != null)
		{
			stage = spots.farthest(cameraYaw);
			special = stage == null ? null : theme.special();
		}
		final List<Spots.Tile> tiles = spots.seats(special == null ? wanted : wanted - 1, stage);
		final int dancers = what.big ? Math.min(Theme.CAPE_DANCERS.size(), tiles.size()) : 0;
		final List<Guest> guests = new ArrayList<>(Theme.CAPE_DANCERS.subList(0, dancers));
		guests.addAll(draw(theme, what.big, tiles.size() - dancers, random));
		final int effect = dancers == 0 ? 0 : weights.of(CapeEmote.of(what.skill));
		int left = HEAVIEST - dancers * effect - (special == null ? 0 : weights.of(special));
		int come = 0;
		while (come < guests.size() && (come == 0 || come < dancers || weights.of(guests.get(come)) <= left))
		{
			left -= weights.of(guests.get(come++));
		}
		guests.subList(come, guests.size()).clear();
		tiles.subList(come, tiles.size()).clear();
		if (!what.big)
		{
			// the first to come greets the player: not the same one every time
			Collections.shuffle(guests.subList(0, Math.min(guests.size(),
				Math.min(FIRST_WAVE, theme.cast().size()))), random);
		}
		final int effects = theme != Theme.HUMAN_PARTY || effect == 0 ? dancers : dancers + Math.max(0, left) / effect;
		if (theme == Theme.GOBLIN_MOB)
		{
			faceOff(guests, tiles, dancers);
		}
		if (special != null)
		{
			guests.add(special);
			tiles.add(stage);
		}
		final List<Role> roles = new ArrayList<>(guests.size());
		for (int number = 0; number < guests.size(); number++)
		{
			final boolean caped = what.big && (number < dancers || theme == Theme.HUMAN_PARTY);
			final boolean isSpecial = special != null && number == guests.size() - 1;
			roles.add(role(guests.get(number), number, arrives(number, isSpecial, what.big), tiles.get(number),
				caped ? CapeEmote.of(what.skill) : null, caped && number < effects, dance,
				what.big && !isSpecial));
		}
		return roles;
	}

	/**
	 * The tick a guest's puff begins. The first wave comes one after the other, the special guest right behind it; the
	 * second wave comes after the plugin's look.
	 */
	private static int arrives(int number, boolean special, boolean big)
	{
		final int apart = big ? APART_WHEN_BIG : APART;
		if (special)
		{
			return FIRST_WAVE * apart;
		}
		return number < FIRST_WAVE ? number * apart : Role.LOOK + 1 + (number - FIRST_WAVE) * APART_WHEN_BIG;
	}

	private static Role role(Guest guest, int number, int arrives, Spots.Tile tile, CapeEmote cape, boolean effect,
		Dance dance, boolean jumps)
	{
		final Move move;
		final int offset;
		if (cape != null)
		{
			move = Move.of(cape.emote());
			offset = 0;
		}
		else if (guest.move() != null)
		{
			move = guest.move();
			offset = number * OWN_MOVE_APART;
		}
		else
		{
			move = dance.move(number);
			offset = dance.offset(number);
		}
		return new Role(guest, number, arrives, move, offset, cape, effect,
			tile.dx * Moves.TILE, tile.dy * Moves.TILE, jumps);
	}

	/**
	 * {@code count} of the theme's guests: those who come first, then the others at random, then round again with the
	 * whole cast shuffled. At a huge Human Party the first round is the armed ones, since the others are the dancers.
	 */
	private static List<Guest> draw(Theme theme, boolean big, int count, Random random)
	{
		final List<Guest> cast = theme.cast();
		final List<Guest> drawn = new ArrayList<>();
		final List<Guest> others = new ArrayList<>();
		for (final Guest guest : cast)
		{
			if (big && theme == Theme.HUMAN_PARTY && Theme.CAPE_DANCERS.contains(guest))
			{
				continue;
			}
			(guest.isFirst() ? drawn : others).add(guest);
		}
		Collections.shuffle(others, random);
		drawn.addAll(others);
		while (drawn.size() < count)
		{
			final List<Guest> again = new ArrayList<>(cast);
			Collections.shuffle(again, random);
			drawn.addAll(again);
		}
		return drawn.subList(0, count);
	}

	/**
	 * Puts the two generals on opposite sides: General Wartface swaps tiles with whoever has the tile nearest to the
	 * mirror image of General Bentnoze's. The dancers, the first {@code dancers} guests, keep theirs.
	 */
	private static void faceOff(List<Guest> guests, List<Spots.Tile> tiles, int dancers)
	{
		final List<Guest> cast = Theme.GOBLIN_MOB.cast();
		final int red = guests.indexOf(cast.get(0));
		final int green = guests.indexOf(cast.get(1));
		if (red < 0 || green < 0)
		{
			return;
		}
		final Spots.Tile bentnoze = tiles.get(red);
		int across = green;
		int nearest = Integer.MAX_VALUE;
		for (int i = dancers; i < guests.size(); i++)
		{
			final int dx = tiles.get(i).dx + bentnoze.dx;
			final int dy = tiles.get(i).dy + bentnoze.dy;
			if (i != red && dx * dx + dy * dy < nearest)
			{
				across = i;
				nearest = dx * dx + dy * dy;
			}
		}
		Collections.swap(tiles, green, across);
	}

	/**
	 * How long a party lasts, in ticks. A huge one lasts at least 15 seconds and long enough for the cape emote.
	 *
	 * @param seconds the player's setting
	 * @param emoteTicks the length of the cape emote
	 */
	static int length(int seconds, boolean big, int emoteTicks)
	{
		final int set = seconds * TICKS_A_SECOND;
		return big ? Math.max(Math.max(set, BIG_AT_LEAST), Role.CAPES_START + emoteTicks + AFTER_THE_EMOTE) : set;
	}
}

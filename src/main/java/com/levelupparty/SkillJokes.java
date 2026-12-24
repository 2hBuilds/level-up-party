package com.levelupparty;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import net.runelite.api.Skill;

/** What one guest a party jokes about the skill that was gained. */
final class SkillJokes
{
	private SkillJokes()
	{
	}

	/** The jokes about this skill; none for a skill this version does not know. */
	static List<String> about(Skill skill)
	{
		switch (skill)
		{
			case ATTACK:
				return jokes("Remind me not to anger you!", "Sharp work!", "Stab stab stab!");
			case STRENGTH:
				return jokes("Do you even lift? Yes!", "Look at those arms!", "Can you open this jar?");
			case DEFENCE:
				return jokes("Nothing gets past you!", "Tough as nails!", "Not a scratch on you!");
			case HITPOINTS:
				return jokes("So much heart!", "You'll outlive us all!", "Hard to kill!");
			case RANGED:
				return jokes("Right on target!", "Bullseye!", "What a shot!");
			case PRAYER:
				return jokes("Bless you!", "Praise be!", "Somebody up there likes you!");
			case MAGIC:
				return jokes("Simply magical!", "Abracadabra!", "Spellbinding!");
			case COOKING:
				return jokes("Something smells good!", "And it's not even burnt!", "Save me a plate!");
			case WOODCUTTING:
				return jokes("Tree-mendous!", "Timber!", "You're branching out!");
			case FLETCHING:
				return jokes("Straight as an arrow!", "No strings attached!", "Take a bow!");
			case FISHING:
				return jokes("What a catch!", "O-fish-ally amazing!", "I'm hooked!");
			case FIREMAKING:
				return jokes("You're on fire!", "That's lit!", "Nice and toasty!");
			case CRAFTING:
				return jokes("Crafty!", "What a gem!", "Handmade with love!");
			case SMITHING:
				return jokes("Nailed it!", "Strike while it's hot!", "Nerves of steel!");
			case MINING:
				return jokes("You rock!", "Can you dig it?", "Solid as a rock!");
			case HERBLORE:
				return jokes("What's in that potion?", "Drink up!", "Potent stuff!");
			case AGILITY:
				return jokes("Didn't even trip!", "Nice landing!", "Slow down, wait for me!");
			case THIEVING:
				return jokes("Who took my coins?", "Hands where I can see them!", "You stole the show!");
			case SLAYER:
				return jokes("What did they ever do to you?", "Slay!", "Task complete!");
			case FARMING:
				return jokes("Look how you've grown!", "Outstanding in your field!", "You reap what you sow!");
			case RUNECRAFT:
				return jokes("Worth every lap!", "Runes for everyone!", "You got the essence of it!");
			case HUNTER:
				return jokes("Got 'em!", "It's a trap!", "Gotcha!");
			case CONSTRUCTION:
				return jokes("Can I move in?", "Raise the roof!", "Home sweet home!");
			case SAILING:
				return jokes("Aye aye, captain!", "Smooth sailing!", "Anchors aweigh!");
			default:
				return Collections.emptyList();
		}
	}

	private static List<String> jokes(String... jokes)
	{
		return Arrays.asList(jokes);
	}
}

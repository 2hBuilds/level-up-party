package com.levelupparty;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import javax.annotation.Nullable;
import net.runelite.api.gameval.AnimationID;
import net.runelite.api.gameval.NpcID;

/**
 * The themes and everybody in them. RuneLite stores the NAMES, so they are frozen at the first release; the words the
 * player reads may change.
 */
public enum Theme
{
	HUMAN_PARTY("Human Party"),
	DRUNKEN_DWARVES("Drunken Dwarves"),
	ANIMAL_FARM("Animal Farm"),
	PENGUIN_BAND("Penguin Band"),
	GRAVEYARD_BASH("Graveyard Bash"),
	GOBLIN_MOB("Goblin Mob"),
	/** One of the six above; it has no cast of its own. */
	SURPRISE_ME("Surprise me");

	/** The eight unarmed humans, who do the cape emotes of a huge party. */
	static final List<Guest> CAPE_DANCERS = guests(
		human(NpcID.MONKADVENTURERPG, "Monk", AnimationID.HUMAN_READY),
		human(NpcID.WIZARD_FRUMSCONE, "Wizard Frumscone", AnimationID.HUMAN_READY),
		human(NpcID.W_ARDOUNGECITIZENLADY1, "Woman", AnimationID.HUMAN_READY),
		human(NpcID.JAIL_THIEF, "Thief", AnimationID.PRISONER_READY_CRYING),
		human(NpcID.MISC_BANKER, "Banker", AnimationID.HUMAN_READY),
		human(NpcID.AVAN_FITZHARMON_MAN, "Man", AnimationID.HUMAN_READY),
		human(NpcID.CHAOSMONK1, "Monk of Zamorak", AnimationID.HUMAN_READY),
		human(NpcID.DSKIN_W_ARDOUNGECITIZEN2, "Woman", AnimationID.HUMAN_READY));

	/** What the cape dancers say. */
	static final List<String> LINES_AT_99 = text("99 {SKILL}!!", "You did it!", "Cape time!", "What a legend!",
		"Finally!");
	/** The cape dancers' toasts, see {@link #toasts}. */
	static final List<String> TOASTS_AT_99 = text("99 {SKILL}!!", "Gz on 99 {skill}!", "99 {skill}, what a legend!");

	private static final List<Guest> HUMANS = humans();

	private static final List<Guest> DWARVES = guests(
		dwarf(NpcID.MACRO_DWARF, "Drunken Dwarf", AnimationID.DWARF_DRUNKREADY, AnimationID.DWARF_DRUNKWAVE,
			"*hic* Gz!", "Another round!").comesFirst(),
		dwarf(NpcID.DWARF_NORMAL, "Dwarf", AnimationID.DWARF_READY, AnimationID.FORGETTABLE_EVIL_DWARF_LAUGH,
			"Hahaha!").comesFirst(),
		dwarf(NpcID.FAI_BLACK_GUARD_01, "Black Guard", AnimationID.DWARF_READY, AnimationID.DWARF_CLINK_BEERGLASS),
		dwarf(NpcID.DWARF_MOUNTAIN, "Dwarf", AnimationID.DWARF_READY, AnimationID.DWARF_DRUNKWAVE),
		dwarf(NpcID.FAI_FALADOR_DWARF_NORMAL1, "Dwarf", AnimationID.DWARF_READY, AnimationID.DWARF_DRUNKWAVE),
		dwarf(NpcID.FAI_DWARF_WORKER_01, "Dwarf", AnimationID.DWARF_READY, AnimationID.DWARF_DRUNKWAVE),
		dwarf(NpcID.FAI_FALADOR_DWARF_NORMAL2, "Dwarf", AnimationID.DWARF_READY,
			AnimationID.FORGETTABLE_EVIL_DWARF_LAUGH, "Hahaha!"),
		dwarf(NpcID.FAI_DWARF_WORKER_02, "Dwarf", AnimationID.DWARF_READY, AnimationID.DWARF_CLINK_BEERGLASS,
			"Cheers!"),
		dwarf(NpcID.FAI_DWARF_WORKER_PATROL_01, "Engineering assistant", AnimationID.FAI_DWARF_READY_CRATE,
			AnimationID.FORGETTABLE_EVIL_DWARF_LAUGH),
		dwarf(NpcID.MACRO_DWARF, "Drunken Dwarf", AnimationID.DWARF_DRUNKREADY, AnimationID.DWARF_DRUNKREADY,
			"*hic* ...what are we celebrating?"));

	private static final List<Guest> FARM = guests(
		animal(NpcID.COW, "Cow", AnimationID.COW_JUST_READY_UPDATE, Move.Extra.HOP,
			"Moo!", "Moo-ve over, {level} {skill}!").comesFirst(),
		Guest.of(NpcID.FARMER1, "Farmer", AnimationID.HUMAN_READY, Move.of(AnimationID.EMOTE_DANCE_SCOTTISH),
			"Gz on {level} {skill}!").comesFirst(),
		animal(NpcID.CHICKEN, "Chicken", AnimationID.LORE_CHICKEN_READY, Move.Extra.HOP_AND_SPIN,
			"Bawk!", "Egg-cellent!").comesFirst(),
		animal(NpcID.ROOSTER, "Rooster", AnimationID.LORE_CHICKEN_READY, Move.Extra.HOP_AND_SPIN,
			"Cock-a-doodle-gz!"),
		animal(NpcID.SHEEPSHEERED, "Sheep", AnimationID.GOAT_UPDATE_READY, Move.Extra.HOP, "Baaa-rilliant!"),
		animal(NpcID.PIG_1, "Pig", AnimationID.FARMING_PIG_READY, Move.Extra.HOP, "Oink! Gz!").lit(15, 0),
		animal(NpcID.COW2_CALF, "Cow calf", AnimationID.COW_JUST_READY_UPDATE, Move.Extra.HOP, "Moo?"),
		animal(NpcID.KW_DUCK_GUY, "Duck", AnimationID.DUCK_REWORK_LAND_READY_EXTRA, Move.Extra.HOP, "Quack!"));

	private static final List<Guest> PENGUINS = guests(
		still(NpcID.PENG_PING_INSTRUMENT2, "Ping", AnimationID.PENG_COWBELL_READY, "Gz gz gz!").comesFirst(),
		still(NpcID.PENG_PONG_INSTRUMENT2, "Pong", AnimationID.PENG_BONGO_READY, "This one's for you!").comesFirst(),
		penguin(AnimationID.PENG_EMOTE_SPIN),
		penguin(AnimationID.PENG_EMOTE_CHEER),
		penguin(AnimationID.PENG_EMOTE_CLAP),
		penguin(AnimationID.PENG_GENTOO_STARJUMP),
		Guest.of(NpcID.PENG_KGP_CUTSCENE, "KGP Guard", AnimationID.PENG_GENTOO_READY,
			Move.of(AnimationID.PENG_EMOTE_FLAP), "This party is top secret."),
		Guest.of(NpcID.PENG_NOODLE, "Noodle", AnimationID.PENG_GENTOO_READY, Move.of(AnimationID.PENG_EMOTE_CHEER),
			"Grats!"));

	private static final List<Guest> UNDEAD = guests(
		zombie(NpcID.BREAK_ZOMB_NECK, "Zombie", "Braaains... and gz", "Graaats").comesFirst(),
		zombie(NpcID.COUNT_DRAYNOR, "Count Draynor", "I vant to say... gz!").comesFirst(),
		zombie(NpcID.SKULL_SKELETON, "Skeleton", "Dead good!", "{level} {skill}? I'm rattled!").lit(5, 0),
		zombie(NpcID.BREAK_ZOMB_WAIST, "Zombie", "Graaats"),
		zombie(NpcID.SOS_DEATH_ANKOU, "Ankou", "Gz from beyond!"),
		animal(NpcID.GHOST, "Ghost", AnimationID.GHOST_UPDATE_TENDRILL_READY, Move.Extra.BOB, "Wooo!").lit(20, 20),
		animal(NpcID.DESERTTREASURE_MUMMY_1, "Mummy", AnimationID.MUMMY_UPDATE_CIVILLIAN_READY, Move.Extra.HOP,
			"That's a wrap!"));

	private static final List<Guest> GOBLINS = guests(
		goblin(NpcID.GENERAL_BENTNOZE_RED, "General Bentnoze",
			AnimationID.SLICE_SURFACE_GOBLIN_SQUAT_GENERALS_READY, "RED!", "Red party best party!")
			.lit(15, 0).comesFirst(),
		goblin(NpcID.GENERAL_WARTFACE_GREEN, "General Wartface",
			AnimationID.SLICE_SURFACE_GOBLIN_SQUAT_GENERALS_READY, "GREEN!", "Green party best party!")
			.lit(15, 0).comesFirst(),
		goblin(NpcID.GOBLIN_RED_SOLDIER_2, "Goblin", AnimationID.SLICE_SURFACE_GOBLIN_SQUAT_READY,
			"Gz gz gz!", "{level} {skill}? Big number!").lit(15, 0),
		goblin(NpcID.GOBLIN_RED_SOLDIER_3, "Goblin", AnimationID.SLICE_SURFACE_GOBLIN_SQUAT_READY_SPEAR,
			"Gz gz gz!", "{level} {skill}? Big number!").lit(15, 0),
		goblin(NpcID.CATWALK_GOBLIN_BROWN, "Grubfoot", AnimationID.SLICE_SURFACE_GOBLIN_SQUAT_READY,
			"Grubfoot happy!").lit(15, 0),
		goblin(NpcID.GOBLIN_COOK, "Goblin Cook", AnimationID.SLICE_SURFACE_GOBLIN_SQUAT_READY, "Cake ready!"));

	private static final Guest VELDABAN = dwarf(NpcID.DWARF_CITY_BLACK_GUARD_LEADER_CUTSCENE, "Commander Veldaban",
		AnimationID.DWARF_READY, AnimationID.DWARF_DRUNKWAVE, "The Black Guard salutes you!").sized(150);
	private static final Guest BRUTUS = animal(NpcID.COWBOSS, "Brutus", AnimationID.COW_BOSS_IDLE, Move.Extra.BOB,
		"MOOOO!");
	private static final Guest PAX = Guest.of(NpcID.PENG_PESCALING_CUTSCENE, "Pescaling Pax",
		AnimationID.PENG_GENTOO_READY, Move.of(AnimationID.PENG_EMOTE_CHEER), "Splendid work, comrade!").sized(200);
	private static final Guest DEATH = still(NpcID.DEATH_OFFICE_DEATH, "Death", AnimationID.GRIM_REAPER_READY,
		"NOT YET.");
	private static final Guest GRAARDOR = animal(NpcID.GODWARS_BANDOS_AVATAR, "General Graardor",
		AnimationID.GODWARS_BANDOS_READY, Move.Extra.BOB, "WELL FOUGHT!");

	private static final List<String> HUMAN_LINES = text("Grats!", "Gz on {level} {skill}!", "{level} {skill}, nice!",
		"Woohoo!", "Party time!", "Big gz!", "{next} next!");
	private static final List<String> DWARF_LINES = text("Cheers!", "Drinks are on you!",
		"{level} {skill}? I'll drink to that!", "To the hero of the hour!");

	private static final List<String> HUMAN_TOASTS = text("Gz on {level} {skill}!", "{level} {skill}, nice!",
		"Grats on {level} {skill}!", "{level} {skill}! Let's go!");
	private static final List<String> DWARF_TOASTS = text("{level} {skill}? I'll drink to that!",
		"A toast to {level} {skill}!");
	private static final List<String> FARM_TOASTS = text("{level} {skill}! Holy cow!", "Gz on {level} {skill}!");
	private static final List<String> PENGUIN_TOASTS = text("Cool, {level} {skill}!", "{level} {skill}? Ice one!");
	private static final List<String> UNDEAD_TOASTS = text("{level} {skill}? Dead good!",
		"{level} {skill}? To die for!");
	private static final List<String> GOBLIN_TOASTS = text("{level} {skill}? Big number!",
		"{level} {skill}! Goblins happy!");

	private final String words;

	Theme(String words)
	{
		this.words = words;
	}

	/** Who can come, in the table's order; the special guest is not among them. */
	List<Guest> cast()
	{
		switch (this)
		{
			case HUMAN_PARTY:
				return HUMANS;
			case DRUNKEN_DWARVES:
				return DWARVES;
			case ANIMAL_FARM:
				return FARM;
			case PENGUIN_BAND:
				return PENGUINS;
			case GRAVEYARD_BASH:
				return UNDEAD;
			case GOBLIN_MOB:
				return GOBLINS;
			default:
				return Collections.emptyList();
		}
	}

	/** The lines anybody in the theme may say; none for a theme whose guests each have their own. */
	List<String> lines()
	{
		switch (this)
		{
			case HUMAN_PARTY:
				return HUMAN_LINES;
			case DRUNKEN_DWARVES:
				return DWARF_LINES;
			default:
				return Collections.emptyList();
		}
	}

	/**
	 * The lines that name the level and the skill. At every party somebody says one, whoever it is; none for Surprise me,
	 * which throws no party of its own.
	 */
	List<String> toasts()
	{
		switch (this)
		{
			case HUMAN_PARTY:
				return HUMAN_TOASTS;
			case DRUNKEN_DWARVES:
				return DWARF_TOASTS;
			case ANIMAL_FARM:
				return FARM_TOASTS;
			case PENGUIN_BAND:
				return PENGUIN_TOASTS;
			case GRAVEYARD_BASH:
				return UNDEAD_TOASTS;
			case GOBLIN_MOB:
				return GOBLIN_TOASTS;
			default:
				return Collections.emptyList();
		}
	}

	/** The guest who comes only to a huge party, or null. */
	@Nullable
	Guest special()
	{
		switch (this)
		{
			case DRUNKEN_DWARVES:
				return VELDABAN;
			case ANIMAL_FARM:
				return BRUTUS;
			case PENGUIN_BAND:
				return PAX;
			case GRAVEYARD_BASH:
				return DEATH;
			case GOBLIN_MOB:
				return GRAARDOR;
			default:
				return null;
		}
	}

	/** The theme asked for, or for Surprise me one of the six that was not the last one. */
	static Theme pick(Theme wanted, @Nullable Theme last, Random random)
	{
		if (wanted != SURPRISE_ME)
		{
			return wanted;
		}
		final List<Theme> others = new ArrayList<>(Arrays.asList(values()));
		others.remove(SURPRISE_ME);
		others.remove(last);
		return others.get(random.nextInt(others.size()));
	}

	@Override
	public String toString()
	{
		return words;
	}

	private static List<Guest> humans()
	{
		final List<Guest> all = new ArrayList<>(CAPE_DANCERS);
		all.add(human(NpcID.HOS_TOWN_GUARD_01, "Guard", AnimationID.HUMAN_READY));
		all.add(human(NpcID.KNIGHT_OF_ARDOUGNE, "Knight of Ardougne", AnimationID.HUMAN_READY));
		all.add(human(NpcID.ARDOUGNE_PALADIN2, "Paladin", AnimationID.HUMAN_READY));
		all.add(human(NpcID.FAI_BARBARIAN_1, "Barbarian", AnimationID.BARROW_DHAROK_READY));
		all.add(human(NpcID.FARMER1, "Farmer", AnimationID.HUMAN_READY));
		all.add(human(NpcID.HERO, "Hero", AnimationID.HUMAN_READY));
		all.add(human(NpcID.BLACK_KNIGHT, "Black Knight", AnimationID.HUMAN_READY));
		all.add(human(NpcID.WIZARDADVENTUTERPG, "Wizard", AnimationID.HUMAN_STAFFREADY));
		return Collections.unmodifiableList(all);
	}

	private static List<Guest> guests(Guest... guests)
	{
		return Collections.unmodifiableList(Arrays.asList(guests));
	}

	private static List<String> text(String... lines)
	{
		return Collections.unmodifiableList(Arrays.asList(lines));
	}

	/** A human of the Human Party: the dance decides what it does. */
	private static Guest human(int npc, String name, int stand)
	{
		return Guest.of(npc, name, stand, null);
	}

	private static Guest dwarf(int npc, String name, int stand, int move, String... lines)
	{
		return Guest.of(npc, name, stand, Move.of(move), lines);
	}

	/** A guest with no dance of its own: it stands, and the code moves it. */
	private static Guest animal(int npc, String name, int stand, Move.Extra extra, String... lines)
	{
		return Guest.of(npc, name, stand, Move.of(stand).with(extra), lines);
	}

	/** A guest whose standing animation is all it does. */
	private static Guest still(int npc, String name, int stand, String... lines)
	{
		return Guest.of(npc, name, stand, Move.of(stand), lines);
	}

	private static Guest penguin(int move)
	{
		return Guest.of(NpcID.PENG_GENERIC_SURFACE, "Penguin", AnimationID.PENG_GENTOO_READY, Move.of(move),
			"Noot!", "Ice one!", "Cool, {level} {skill}!");
	}

	private static Guest zombie(int npc, String name, String... lines)
	{
		return Guest.of(npc, name, AnimationID.HUMAN_READY, Move.of(AnimationID.ZOMBIE_DANCE), lines);
	}

	private static Guest goblin(int npc, String name, int stand, String... lines)
	{
		return Guest.of(npc, name, stand, Move.of(AnimationID.SURFACE_GOBLIN_UPDATE_DANCE), lines);
	}
}

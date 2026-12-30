package com.levelupparty;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.runelite.api.Client;
import net.runelite.api.CollisionData;
import net.runelite.api.GameState;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.util.Text;

/**
 * Notices the level, waits for the right moment, throws the party and ends it. There is one live party at most. Client
 * thread only.
 */
final class PartyManager
{
	/** XP told in the first so many game ticks after a login or a hop is not to be trusted. */
	private static final int UNTRUSTED_TICKS = 2;
	/** A fight goes on for so many game ticks after a hitsplat. */
	private static final int FIGHT_TICKS = 8;
	/** How long the words of a refused button stay, in game ticks. */
	private static final int REFUSED_TICKS = 8;
	private static final int HUGE_LEVEL = 99;
	/** A party's frames are counted from this tick of it, when its first wave is there. */
	private static final int COUNT_FROM = 60;

	private final Client client;
	private final LevelUpPartyConfig config;
	private final ModelShop shop;
	private final PartyStage stage;
	private final Random random;
	private final Consumer<String> tell;
	private final Consumer<Boolean> tellPaused;
	private final LevelWatcher watcher = new LevelWatcher();
	private final WaitingPlace waiting = new WaitingPlace();
	private final FrameClock clock = new FrameClock();
	private final Heard heard = new Heard();

	private int gameTick;
	/** How many game ticks XP is still ignored for. */
	private int untrusted = UNTRUSTED_TICKS;
	private int lastHit = -FIGHT_TICKS - 1;
	/** There was a fight in the instance the player is in: a raid, or a boss's own room. A house has none. */
	private boolean foughtHere;
	/** "Pause until logout": no level's party until the player resumes them or logs out. */
	private boolean paused;

	/** The level whose party is on, or null for a party that the player asked for with a button. */
	@Nullable
	private Celebration on;

	/** The theme of the next party, picked ahead so that its models are ready. */
	private Theme next;
	private Theme lastTheme;
	private Dance lastDance;

	/** The party's middle, as a world tile. */
	private int worldX;
	private int worldY;
	/** Where the player was last seen on land; a boat has its own local points. */
	private LocalPoint onLand;
	/** The scene is being loaded: the party stands still with nothing in the scene. */
	private boolean loading;

	/** The grey line last told. */
	private String said;
	/** Why the last button did nothing, shown until {@link #refusedUntil}. */
	@Nullable
	private String refused;
	private int refusedUntil;

	/**
	 * @param tell takes the sidebar's grey line whenever it changes
	 * @param tellPaused takes whether the parties are paused whenever that changes
	 */
	PartyManager(Client client, LevelUpPartyConfig config, ModelShop shop, PartyStage stage, Random random,
		Consumer<String> tell, Consumer<Boolean> tellPaused)
	{
		this.client = client;
		this.config = config;
		this.shop = shop;
		this.stage = stage;
		this.random = random;
		this.tell = tell;
		this.tellPaused = tellPaused;
	}

	/** The plugin started; XP can be trusted at once when the player is already logged in. */
	void start()
	{
		if (client.getGameState() == GameState.LOGGED_IN)
		{
			store();
			untrusted = 0;
		}
		pickNext();
	}

	void xp(Skill skill, int xp)
	{
		if (untrusted > 0 || inMatch())
		{
			return;
		}
		final LevelUp up = watcher.xpChanged(skill, xp, config.past99());
		if (up == null)
		{
			return;
		}
		final Celebration what = PartyRules.celebrate(up, config.hugeAt99(),
			config.when() == LevelUpPartyConfig.When.EVERY_LEVEL, PartyRules.pickedLevels(config.levels()));
		if (what != null)
		{
			waiting.offer(what);
		}
	}

	/** @param mine whether the hitsplat is on the player or dealt by them */
	void hitsplat(boolean mine)
	{
		if (mine)
		{
			lastHit = gameTick;
			foughtHere |= client.getTopLevelWorldView().isInstance();
		}
	}

	void gameTick()
	{
		gameTick++;
		foughtHere &= client.getTopLevelWorldView().isInstance();
		if (inMatch())
		{
			if (untrusted == 0)
			{
				// the match's levels may have come just before the word that it is on
				waiting.takeBack();
			}
			distrust();
		}
		else if (untrusted > 0 && --untrusted == 0)
		{
			store();
		}
		if (stage.isOpen())
		{
			if (on != null && !PartyRules.wanted(wishes()).starts())
			{
				putOff();
			}
		}
		else if (waiting.waiting() != null)
		{
			throwWaiting(waiting.waiting());
		}
		waiting.settle();
		tellLine();
	}

	void clientTick()
	{
		final Player player = client.getLocalPlayer();
		if (stage.isOpen())
		{
			if (player == null)
			{
				stage.clear();
			}
			else if (!loading)
			{
				if (player.getWorldView().isTopLevel())
				{
					onLand = player.getLocalLocation();
				}
				stage.tick(onLand);
				look();
			}
		}
		else if (loggedIn())
		{
			shop.prepareNext();
		}
	}

	/** @param nanos the moment a frame begins */
	void frame(long nanos)
	{
		clock.frame(nanos);
	}

	/** One look at the frame rate a party: when the game has become much slower, nobody else comes. */
	private void look()
	{
		if (stage.at() == COUNT_FROM)
		{
			clock.mark();
		}
		else if (stage.at() == Role.LOOK && clock.muchSlower())
		{
			stage.turnAway();
		}
	}

	void gameState(GameState state)
	{
		switch (state)
		{
			case LOADING:
				stage.hide();
				loading = true;
				break;
			case LOGGED_IN:
				if (loading && stage.isOpen())
				{
					comeBack();
				}
				loading = false;
				shop.prepare(cast(next), dances(next));
				break;
			case LOGGING_IN:
				distrust();
				refused = null;
				break;
			case HOPPING:
				distrust();
				end();
				break;
			case LOGIN_SCREEN:
				distrust();
				end();
				refused = null;
				foughtHere = false;
				pause(false);
				waiting.clear();
				shop.forget();
				break;
			case CONNECTION_LOST:
				end();
				break;
			default:
				break;
		}
		tellLine();
	}

	/** The setting "Theme" changed. */
	void themeChanged()
	{
		pickNext();
	}

	/**
	 * One of the sidebar's two buttons; the huge party at 99 when {@code big}. A party that is on makes way, so that a
	 * player who changes a setting sees it at once. The waiting level is left alone. The ordinary one is for any skill and
	 * level, so that whoever has a 99 in everything sees the others too. Where a level's party waits, this one does not:
	 * whoever presses the button wants it.
	 */
	void throwParty(boolean big)
	{
		final Verdict verdict = PartyRules.possible(place());
		if (verdict.starts())
		{
			refused = null;
			stage.clear();
			begin(big ? new Celebration(watcher.lastGained(), HUGE_LEVEL, true) : PartyRules.example(random));
			on = null;
		}
		else
		{
			refused = verdict.words();
			refusedUntil = gameTick + REFUSED_TICKS;
		}
		tellLine();
	}

	/** The sidebar's pause button. A party that is on ends; a level waits until the parties are resumed. */
	void togglePause()
	{
		pause(!paused);
		if (paused && stage.isOpen())
		{
			putOff();
		}
		tellLine();
	}

	private void pause(boolean now)
	{
		if (now != paused)
		{
			paused = now;
			tellPaused.accept(now);
		}
	}

	/** The plugin stopped: nothing of ours stays registered. */
	void stop()
	{
		end();
		waiting.clear();
		shop.forget();
	}

	/** Ends the party where it is not wanted. When it had hardly begun, its level waits for another. */
	private void putOff()
	{
		final boolean again = on != null && stage.hasHardlyBegun();
		stage.clear();
		if (again)
		{
			final Celebration newer = waiting.waiting();
			waiting.offer(on);
			if (newer != null)
			{
				waiting.offer(newer);
			}
		}
	}

	private void end()
	{
		stage.clear();
		loading = false;
	}

	private void distrust()
	{
		untrusted = UNTRUSTED_TICKS;
		watcher.reset();
	}

	/** Takes every skill's XP as it is now, so that only what comes after counts. */
	private void store()
	{
		watcher.reset();
		for (final Skill skill : Skill.values())
		{
			watcher.xpChanged(skill, client.getSkillExperience(skill), config.past99());
		}
	}

	/** Begins the waiting level's party, or lets the level wait. */
	private void throwWaiting(Celebration what)
	{
		final Verdict verdict = PartyRules.verdict(place(), config.duringFights());
		if (verdict.starts())
		{
			waiting.clear();
			begin(what);
			on = what;
		}
	}

	private boolean loggedIn()
	{
		return client.getGameState() == GameState.LOGGED_IN && client.getLocalPlayer() != null;
	}

	/** The Wilderness, or a part of a PvP world where players can attack each other. */
	private boolean pvp()
	{
		return client.getVarbitValue(VarbitID.INSIDE_WILDERNESS) == 1
			|| client.getVarbitValue(VarbitID.PVP_AREA_CLIENT) == 1;
	}

	/**
	 * A boss's health bar is at the top of the screen. The bar itself is asked too: its numbers may be left over from an
	 * earlier fight. A player who turned the bar off in the game's settings has none, and their boss fights in the open
	 * count as ordinary fights.
	 */
	private boolean bossFight()
	{
		if (client.getVarbitValue(VarbitID.HPBAR_HUD_BOSS) != 1 || client.getVarbitValue(VarbitID.HPBAR_HUD_BASEHP) <= 0)
		{
			return false;
		}
		final Widget bar = client.getWidget(InterfaceID.HpbarHud.HP);
		return bar != null && !bar.isHidden();
	}

	/** Where the player is, as far as their own wishes go: the pause and the two switches. */
	private Place wishes()
	{
		final Place place = new Place();
		place.paused = paused;
		place.pvp = !config.inPvp() && pvp();
		if (!config.inRaids())
		{
			place.raid = foughtHere || client.getVarbitValue(VarbitID.RAIDS_CLIENT_INDUNGEON) == 1;
			place.boss = bossFight();
		}
		return place;
	}

	/** In a Last Man Standing match, which lends the player levels up to 99 and takes them back after it. */
	private boolean inMatch()
	{
		return client.getVarbitValue(VarbitID.BR_INGAME) != 0;
	}

	private Place place()
	{
		final Place place = wishes();
		place.loggedIn = loggedIn();
		if (!place.loggedIn)
		{
			return place;
		}
		place.cutscene = client.getVarbitValue(VarbitID.CUTSCENE_STATUS) == 1;
		place.onBoat = !client.getLocalPlayer().getWorldView().isTopLevel();
		place.fighting = gameTick - lastHit <= FIGHT_TICKS;
		place.room = spots().any();
		return place;
	}

	/** The free tiles round the player. */
	private Spots spots()
	{
		final WorldView view = client.getTopLevelWorldView();
		final CollisionData[] maps = view.getCollisionMaps();
		final CollisionData map = maps == null ? null : maps[view.getPlane()];
		final LocalPoint player = client.getLocalPlayer().getLocalLocation();
		return Spots.around(map == null ? null : map.getFlags(), player.getSceneX(), player.getSceneY());
	}

	private void begin(Celebration what)
	{
		final WorldView view = client.getTopLevelWorldView();
		final LocalPoint player = client.getLocalPlayer().getLocalLocation();
		final LocalPoint middle = LocalPoint.fromScene(player.getSceneX(), player.getSceneY(), view);
		final WorldPoint world = WorldPoint.fromLocal(view, middle.getX(), middle.getY(), view.getPlane());
		worldX = world.getX();
		worldY = world.getY();

		final Theme theme = next;
		final Dance dance = Dance.pick(config.dance(), lastDance, random);
		lastDance = dance;
		final List<Role> roles = PartyPlan.roles(what, theme, dance, PartyRules.guests(config.guests(), what.big),
			spots(), client.getCameraYaw(), random, shop);
		final int length = PartyPlan.length(config.seconds(), what.big, what.big ? emoteTicks(what.skill) : 0);
		final String name = client.getLocalPlayer().getName();
		final List<SpokenLine> lines = config.speech()
			? Chorus.join(Speech.script(roles, theme, what, name == null ? null : Text.sanitize(name), length,
				config.textEffects(), heard, random), roles, theme, what, length, config.textEffects(), heard,
				random)
			: Collections.emptyList();
		stage.open(roles, lines, middle, view.getPlane(), length);
		clock.remember();
		onLand = player;
		loading = false;

		lastTheme = theme;
		pickNext();
	}

	/** How long the skill's cape emote is, or 0 while it is not there yet. */
	private int emoteTicks(Skill skill)
	{
		final ModelShop.Clip emote = shop.clip(CapeEmote.of(skill).emote());
		return emote == null ? 0 : Moves.length(emote.frameLengths);
	}

	/** The scene has been loaded again: the party goes on round the same world tile, or is over. */
	private void comeBack()
	{
		final WorldView view = client.getTopLevelWorldView();
		final LocalPoint middle = LocalPoint.fromWorld(view, worldX, worldY);
		if (middle == null || view.isInstance() || nearEdge(view, middle))
		{
			stage.clear();
			return;
		}
		stage.standBy(middle);
		onLand = middle;
	}

	/** Whether a guest could stand outside the scene. */
	private static boolean nearEdge(WorldView view, LocalPoint middle)
	{
		final int x = middle.getSceneX();
		final int y = middle.getSceneY();
		return x < Spots.REACH || y < Spots.REACH || x >= view.getSizeX() - Spots.REACH
			|| y >= view.getSizeY() - Spots.REACH;
	}

	private void pickNext()
	{
		next = Theme.pick(config.theme(), lastTheme, random);
		shop.prepare(cast(next), dances(next));
	}

	/** Everybody who may come to a party of this theme. */
	private static List<Guest> cast(Theme theme)
	{
		final List<Guest> cast = new ArrayList<>(theme.cast());
		if (theme.special() != null)
		{
			cast.add(theme.special());
		}
		cast.addAll(Theme.CAPE_DANCERS);
		return cast;
	}

	/** The animations a theme's guests may be asked to do besides their own. */
	private static int[] dances(Theme theme)
	{
		return theme == Theme.HUMAN_PARTY ? Dance.EVERYONE_DIFFERENT.animations : new int[0];
	}

	private void tellLine()
	{
		// the line stays while an area loads: the player is not logged out
		if (client.getGameState() == GameState.LOADING)
		{
			return;
		}
		final String line = line();
		if (!line.equals(said))
		{
			said = line;
			tell.accept(line);
		}
	}

	private String line()
	{
		if (stage.isOpen())
		{
			return Verdict.PARTY_ON;
		}
		if (refused != null && gameTick < refusedUntil)
		{
			return refused;
		}
		if (!loggedIn())
		{
			return Verdict.LOGGED_OUT.words();
		}
		if (paused)
		{
			return Verdict.PAUSED.words();
		}
		if (waiting.waiting() != null)
		{
			final Verdict verdict = PartyRules.verdict(place(), config.duringFights());
			if (!verdict.starts())
			{
				return verdict.words();
			}
		}
		return config.when() == LevelUpPartyConfig.When.LEVELS_I_PICK ? Verdict.PICKED_LEVELS : Verdict.START.words();
	}
}

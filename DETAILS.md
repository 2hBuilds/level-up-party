# 2h Level Up Party

> The full description: every theme, setting and rule. The short version, with pictures, is the plugin's page on the
> Plugin Hub (the repository's README).

## The party

When you gain a level, guests appear on the free tiles around you, one after another, each in a puff of smoke. They
look at you, dance, talk, and leave in smoke when the time is up. Nobody else sees them, and nothing about them can be
clicked: a click goes to whatever is behind them.

- **What they say.** At least one guest names your level and skill, and in bigger parties one in ten does. One or two
  say your own name, one jokes about the skill, and at least one shouts a long "Gzzzz". The rest say something of their
  own, or draw a word out: "Moooooo!". One party in three opens with a little conversation. They remember the last three
  parties, so you seldom hear the same thing twice. Whoever has nothing to say just then congratulates
  you or calls something out, so nobody stands there silent. Only you see any of it.
- **Where they stand.** Only on tiles you could walk to from where you are, so nobody stands in a wall, in water or
  behind a closed door. With little room, fewer come.
- **If you leave.** The party stays where the level happened until its time is up. It ends early if you go far away or log
  out. It also ends where you want no parties, such as a PvP area; if less than half of it was over, it comes again later.

## The themes

| Theme | Who comes | Special guest at 99 |
|---|---|---|
| Human Party | monks, wizards, knights, bankers and more, doing the player emotes | none: everybody does the cape emote |
| Drunken Dwarves | dwarves with beer | Commander Veldaban |
| Animal Farm | cow, chicken, rooster, sheep, pig, duck and their farmer | Brutus |
| Penguin Band | Ping and Pong with their instruments, and penguins | Pescaling Pax |
| Graveyard Bash | zombies, Count Draynor, a skeleton, a ghost, a mummy | Death |
| Goblin Mob | General Bentnoze, General Wartface and their goblins | General Graardor |

"Surprise me" picks another theme each time, never the same one twice in a row.

**The dances** (Human Party only): Headbang, Twirl, Heel click, Jig, Everyone different, Flash mob, or Random.

## A 99

Three times the guests you set, up to 30, for at least 15 seconds. The guests nearest to you do the cape emote of the
skill you just gained, with its effect. In the Human Party everybody does the emote; in the skills with the biggest effects
only the nearest have the effect too. Turn "Huge party at 99" off and a 99 is a party like any other.

And everyone goes crazy, in this order:

1. The guests nearest to you roar your 99 together, in big letters.
2. Everybody shouts at once.
3. The whole crowd chants your name and jumps with every beat.
4. A wave runs round the circle, twice.
5. All of them shout together one last time, and with a big "CONGRATS ON 99 COOKING!" they are gone in smoke at the same moment.

## When it waits

A level's party starts as soon as it can, and waits until then, however long it takes. Only logging out ends the wait. It
waits while:

- you are in the Wilderness or a dangerous part of a PvP world, unless "Party in PvP areas" is on;
- you are in a raid, or in an instance where you have fought, until you leave it, unless "Party in raids and boss fights" is on;
- a boss's health bar is at the top of your screen, unless that same setting is on. If you turned the bar off in the game's
  settings, a boss outside an instance counts as an ordinary fight;
- you are in any fight, when "Party during fights" is off;
- a cutscene is playing;
- you are on a boat;
- there is no free tile around you;
- you pressed "Pause until logout" in the sidebar. Press "Resume parties" to end the pause, or log out: at your next login
  parties are on again.

Only one level waits at a time: the newest, but a 99 gives way only to another 99. There are parties on every world. Only
the levels that a Last Man Standing match lends you do not count.

"Throw a party" and "Throw a 99 party" work in all of these places, except on a boat or where there is no free tile.

## The settings

| Setting | Choices | At first |
|---|---|---|
| Theme | the six themes, Surprise me | Surprise me |
| Dance | the six dances, Random | Random |
| When | Every level, Levels I pick | Every level |
| My levels | your list, such as "50, 60, 70" | 50, 60, 70, 80, 90, 99 |
| Guests | 1 to 30 | 8 |
| Length | 5 to 20 seconds | 5 seconds |
| Huge party at 99 | on, off | on |
| Party during fights | on, off | on |
| Party in raids and boss fights | on, off | off |
| Party in PvP areas | on, off | off |
| Guests talk | on, off | on |
| Glow and wave text | on, off (off: all plain yellow, nothing flashes) | on |
| Levels past 99 | on, off (levels 100 to 126) | off |
| Show the sidebar button | on, off (off: hidden, and your parties go on) | on |
| Sidebar icon | Goblin, Chicken, Cow, Penguin, Skeleton, Present, Dance floor, Smoke | Goblin |
| 2h coin on the icon | on, off | on |

They are in the sidebar and its settings menu, and on RuneLite's own settings page. "Reset to default" at the bottom puts
them all back.

You do not need the sidebar once you have set it up. "Hide the sidebar button..." in its settings menu takes it away, and
everything goes on as you set it. "Show the sidebar button" on RuneLite's own settings page brings it back.

## Your frame rate

Guests are loaded ahead, a little at a time, so that a party does not make the game stutter. A party also has a limit on how
detailed it may be all together, so a big Goblin Mob brings fewer guests than a big Penguin Band. And after the first eight
guests the plugin looks once at your frame rate: if the game has become much slower, nobody else comes.

## Privacy

The plugin makes no network requests, and it saves nothing but its settings.

# MCA Recruits (Minecraft 1.21.1, NeoForge)

Villagers from MCA Reborn keep their look and name when Villager Recruits turns them into recruits.

Status: 1.5.0, not compiled or tested yet.

## What it does
- When an MCA villager becomes a recruit (work table, hiring through a noble, or becoming a noble),
  its genes, skin, face, eye colour, clothes, hair, traits and height/width are copied onto the recruit
  and saved with it.
- Those recruits are drawn with MCA's own skin, face, clothing and hair layers, at the villager's size.
  Female villagers keep their body shape, and MCA's armour models are used so chestplates fit.
- The MCA name is kept (Recruits already copies the villager's name).
- Family links (1.1): the recruit takes over the villager's ID, so MCA's family tree, marriages
  (to you or to villagers), parents and children stay linked to it. When the recruit dies, its
  family is told like for a villager: the node is marked deceased, relatives grieve and a spouse
  becomes a widow or widower.
- Appearance (1.2, 1.4): an "Appearance" button under the left-hand command buttons in the recruit
  inventory screen opens MCA's own villager editor on the recruit, with only the General and Body
  pages (body, face, skin, eyes, hair, clothes, name, family tree fields). Its Library button
  opens MCA's Skin Library, so custom outfits and hair from it work too. The button only shows for
  the recruit's owner (or an operator). Age, profession, personality, traits and debug values (mood,
  hearts, infection) can't be changed for recruits; the server ignores them too.
- Interact (1.3): an "Interact" button under the right-hand command buttons (above Promote) opens
  MCA's interaction screen, which shows the recruit type (Recruit, Bowman...) instead of a job: talk and
  dialogue choices, gifts, adopt, divorce, and the hearts, mood and personality they change, saved on
  the recruit. Buttons that would move or control the villager (follow, stay, chores, go home, trade,
  inventory, ride, procreate...) are blocked with a message; use the Recruits commands for those.

### 1.5
- Rings, bouquet: sneak + right-click an MCA recruit with a wedding ring, engagement ring, bouquet or
  matchmaker's ring to give it (proposals, engagement, marriage), or use gift mode in Interact.
- Needle and thread / comb: sneak + right-click (owner) opens MCA's clothing / hair screen.
- Talk shortcut: press G (rebindable, "Talk to MCA recruit") while looking at an MCA recruit. Players
  who don't own the recruit can also sneak + right-click with an empty hand.
- Gifts are kept: accepted gifts go into the recruit's inventory (or drop if it's full).
- Widowing: when a recruit's spouse (villager or recruit) dies, the recruit is widowed, even if it's
  in an unloaded area.
- Renames: renaming a recruit (Recruits rename screen or name tag) renames it in the family tree and
  its MCA village.
- Residents and tracker: hired MCA recruits stay residents of their MCA village (removed when they
  die) and keep updating their position for MCA's villager tracker.
- Random MCA looks for recruits that weren't villagers (patrols, recruits bought from nobles, spawn
  eggs, recruits from before this mod).
- Team colours: recruits in a faction wear a sash and armband in the faction's unit colour, over
  their clothes or over the chestplate.
- Family morale: Resistance I while a living relative (spouse, parent, child, sibling, or a player
  spouse) is within 16 blocks. Mourning: Weakness I for a minute when a relative dies, and the owner
  gets a message.
- Config: serverconfig/mcarecruits-server.toml (per world) and config/mcarecruits-client.toml.

## Build it online (no installs)
1. Make a new GitHub repository, for example `mca-recruits`.
2. Upload everything in this folder, including the hidden `.github` folder.
   If `.github` does not upload, use Add file > Create new file, name it
   `.github/workflows/build.yml` and paste the contents in.
3. Open the Actions tab, wait for "Build mod" to finish, and download `mcarecruits-jar`.

## Install
Put the jar in `mods` with NeoForge 1.21.1, Villager Recruits 1.15.2 and MCA Reborn
(written against MCA 7.7.30 to 7.7.37). On a server, everyone needs it.

## How it is built
MCA Reborn can't be downloaded by build tools, so `src/mcaStubs` holds outlines of the few MCA
classes this mod uses. They are only used to compile and are not in the jar. If a future MCA version
renames one of them, the game logs an error and recruits fall back to the Recruits look
(or, for a renamed method, the mod needs an update).

## Not done yet
- Recruits hired with 1.0 have no family links (they got a new ID).
- Recruits with a random look have no MCA family, village or tracker entry.

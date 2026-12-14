# Recruits x TaCZ (Minecraft 1.21.1, NeoForge)

Villager Recruits can fight with TaCZ guns.

Status: not compiled or tested yet.

## Build it online (no installs)
1. Make a free GitHub account and a new repository.
2. Upload everything in this folder, including the hidden `.github` folder.
   If `.github` does not upload, use Add file > Create new file, name it
   `.github/workflows/build.yml` and paste the contents in.
3. Open the Actions tab, wait for "Build mod" to finish, and download `recruitstacz-jar`.

## Build it on your computer
Install JDK 21 and Gradle 8.14, then run `gradle build`. The jar is in `build/libs`.

## Install
Put the jar in `mods` with NeoForge 1.21.1, Villager Recruits 1.15.2 and TaCZ 1.2.0
(plus anything those two require). On a server, everyone needs it.

## In game
- Hire a recruit and put a TaCZ gun in its main hand.
- Unlimited ammo by default. To make them use real ammo, set
  `RangedRecruitsNeedArrowsToShoot = true` in the Recruits server config and put
  TaCZ ammo or ammo boxes in the recruit's inventory.
- Give a sword or axe as well if you want them to switch to melee up close.

## Going prone
Gunners on Hold Position lie down when an enemy is more than 12 blocks away and visible from
the ground. They stand when it gets within 10 blocks, when they need to move, or 5 seconds after
the fighting stops. The gun must support crawling.

## Weapon styles
The numbers live in `GunStyle.java`. Snipers, DMRs, rifles, SMGs, machine guns, shotguns, pistols
and launchers each have their own range, reaction time, pause and spread. SMGs, shotguns and
pistols walk toward distant enemies when they have no follow, hold, move or formation order.
Snipers and machine gunners also go prone without a Hold Position order; shotgun, pistol and
launcher users never do. Recruits change the gun's fire mode as they fight.

## Ammo, sidearms and callouts
With `RangedRecruitsNeedArrowsToShoot = true`, gunners pick up matching ammo within 2 blocks,
restock from their upkeep chest or pack animal (up to 5 magazines), walk back to it when low and
idle, and tell you in chat when they are low or out. A carried pistol takes over when the main gun
is empty, or when a launcher gunner has an enemy close. Reload calls show above your hotbar.

## Accuracy by level
Level 1 gunners are very inaccurate. Accuracy improves evenly with each level up to the server's
`RecruitsMaxXpLevel` (20 by default). Change `ROOKIE_ERROR` in `RecruitGunAttackGoal.java` to tune it.

## Which recruits
Recruit, Shieldman, Bowman, Crossbowman, Nomad, Horseman, Scout, Captain and Commander. Messengers,
siege engineers and nobles are left alone. While carrying a gun, a recruit with a default type name
is called "Rifleman". Armed recruits don't raise shields, shoot bows or make cavalry charges.
Strategic fire works for Bowmen, Crossbowmen, Nomads, Scouts and Captains.

## Limits
- No special aiming pose.
- Name tags are hidden while a recruit is prone.
- Bullet drop compensation is approximate.

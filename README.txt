MEDIEVAL ZOMBIES (Minecraft Java 1.20.1, Forge 47+)

MAKE THE .JAR (one time)
1. Install Java 17 (JDK): https://adoptium.net  -> Temurin 17, keep "Set JAVA_HOME" enabled.
2. Unzip this folder somewhere simple, e.g. C:\mods\medievalzombies
3. Windows: double-click BUILD_MOD.bat
   Mac/Linux: open a terminal in the folder and run:  sh gradlew build
4. The mod is build/libs/medievalzombies-1.20.1-1.0.0.jar

INSTALL
Install Forge 1.20.1, then copy the .jar into your .minecraft/mods folder.
(Windows: press Win+R, type %appdata%\.minecraft\mods)

ZOMBIES (they appear as your threat level rises)
  Peasant   level 0   weak, common
  Footman   level 1   gambeson, spear or scimitar
  Plague    level 2   fast, poisons
  Knight    level 4   plate armor, tough
  Warlord   level 7   big, rare, buffs nearby zombies, drops diamonds

THREAT LEVEL  (type /threat in game)
  Time: +1 every 5 days, up to 5
  Gear: up to 5, from your armor and the best weapon in your inventory
  Each level: about +10% health, +7% damage and a little speed. Also applies to normal zombies.
  Change the numbers in config/medievalzombies-common.toml
  An old world already counts as many days, so try a new world first.

STARTER KIT (once per player)
  Wooden spear, 8 throwing knives, 12 spike barricades, torches, bread.

RECIPES  (crafting table rows, top / middle / bottom, _ = empty)
  S=stick  P=any plank  M=iron ingot or diamond  F=flint  N=iron nugget  L=leather  W=wool
  Wooden spear      __P / _S_ / S__
  Spear             __M / _S_ / S__
  Longsword         _M_ / _M_ / MSM
  Greatsword        _M_ / MMM / _S_
  Scimitar          _MM / _M_ / S__
  Mace              _MM / _MM / S__
  4 Throwing knives _F / S_
  4 Spike barricade S_S / _S_ / PPP
  4 Caltrops        _N_ / N_N
  Gambeson          normal armor shapes, alternating leather and wool (start with leather top-left)
  Knight armor      any order: matching iron armor piece + 2 iron ingots + 1 iron nugget

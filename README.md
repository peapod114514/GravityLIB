# What Is This
Gravity LIB Is A Mod,Use **Commands** **DataPack** Or **Mods** To Modify A Dimension Gravity Multiplier\
Also Comes With An All-Around Operating System Like Outer Wilds

![Mods Title "GRAVITY LIB"](https://cdn.modrinth.com/data/cached_images/532bc7349ee6581bd63721349b5e61966e914ae3.png)

## Gravity Multiplier
Gravity Multiplier Is Main Function Of This Mod,Modify The Gravity Of The Target Dimension Through An Algorithm\
If Gravity Multiplier Is **0** The Control Method Will Be Changed To An Basic All-Directional Control Method,Just Like In The Space

## Zero-Gravity Control Mode
Zero-Gravity Control Mode Is A Optional Affiliate Control System,Like A FPV Drone,Please Make Sure You Enable It When The Gravity Multiplier Is Set To **0**\
Zero-Gravity Control Mode Is Full All-Directional Control Method,Before Enable This Feature,Please Make Sure You Do Not Suffer From Kinetosis

## How To Use
Simple! DownLoad Latest Version,Put It In **mods** Folder,Launch Game,Join Any Saves,And Make Sure You Have Permission Level 3 Or Above(Admin/Owner),Input Commands At The Chat

```Commands
/g_lib
```

/g_lib set:Modify The Gravity Multiplier Of The Target Dimension,Or Enable/Disabled Zero-Gravity Control Mode\
/g_lib reset:Reset Target Dimension To Default(Not Include Modifications To Mods/Data Packs)\
/g_lib allreset:Reset All Dimension To Default(Not Include Modifications To Mods/Data Packs)\
/g_lib reload:HotReload(Yes,That's It)

## Use This Mod In Mod/DataPack
Gravity LIB's Data Access Relies On Json\
Create **data/<namespace>/g_lib/<name>.json** In Your DataPack Or Mod\
This Is Json Template

```json
{
  "dimension": "minecraft:overworld",
  "zero_gravity_control": true,
  "gravity": 0.0
}
```
## Compat Warning
**Gravity Lib Uses Mixin To Implement Some Of Its Features Which Is Somewhat Invasive,This May Conflict With Mods That Use Mixin To Modify\
Causing Some Functions To Be Affected Or Even Crashed\
This Mod Cannot Guarantee Compatibility With Other Mod,If You Encounter Any Issues Please Take Issue On GitHub**
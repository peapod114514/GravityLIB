# 此乃何物

Gravity LIB 是一个可以让你使用 **命令** **数据包**或**模组**来修改维度重力的模组  
而且还"附赠"了一个类似于《Outer Wilds》的全方位操控系统

!\[Mods Title "GRAVITY LIB"](https://cdn.modrinth.com/data/cached\_images/532bc7349ee6581bd63721349b5e61966e914ae3.png)

## 重力倍率

重力倍率时这个模组的主要功能 通过算法来改变目标维度的重力  
如果重力维度为**0** 操控系统将会改为基本的全方位操控系统 就像在太空一样

## 零重力操控模式

零重力操控模式是可选的操控方式 请确保你在重力倍率为**0**时启用  
零重力操控模式是完整的全方位操控系统 在启用这个模式前 请确保你没有晕动症

## 如何使用

简单! 下载最新版,放在游戏的**mods**文件夹 启动游戏 进入任意存档 并确保你拥有3级或以上的管理员权限(Admin/Owner),在聊天框中输入指令

```Commands
/g_lib
```

/g\_lib set:修改目标维度的重力倍率 启用/用零重力操控模式  
/g\_lib reset:重置目标维度至默认值(不包括模组/数据包的修改)  
/g\_lib allreset:重置所有维度至默认值(不包括模组/数据包的修改)  
/g\_lib reload:热重载(对 就这样)

## 将此功能用于你的模组/数据包

Gravity LIB的存读功能都依赖于**Json**  
将**data/<namespace>/g\_lib/<name>.json**创建在你的模组或数据包里  
这是Json模板

```json
{
  "dimension": "minecraft:overworld",
  "zero\_gravity\_control": true,
  "gravity": 0.0
}
```

## 兼容性问题

**Gravity Lib模组使用了Mixin来实现部分功能 具有一定侵入性 这可能会与使用Mixin修改相同类的模组产生冲突  
导致部分功能影响 甚至导致崩溃  
如果遭遇问题 请前往GitHub汇报Issue**
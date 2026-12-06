/* SPDX-License-Identifier: GPL-2.0-only */
package org.openblocks.legacy;
import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.block.Block;
final class LegacyRecipes {
    static ItemStack ingredient(String key,int meta){String[] p=key.split(":",2);Item item=GameRegistry.findItem(p[0],p[1]);if(item==null){Block b=GameRegistry.findBlock(p[0],p[1]);if(b!=null)item=Item.getItemFromBlock(b);}if(item==null)throw new IllegalStateException("Missing recipe ingredient: "+key);return new ItemStack(item,1,meta);}
    static ItemStack output(String key,int count){ItemStack s=ingredient(key,0);s.stackSize=count;return s;}
    static void register(){
        GameRegistry.addRecipe(new net.minecraftforge.oredict.ShapedOreRecipe(output("openblocks_native:elevator_white",1),"WWW","WEW","WWW",'W',net.minecraft.init.Blocks.wool,'E',net.minecraft.init.Items.ender_pearl));
        GameRegistry.addRecipe(new net.minecraftforge.oredict.ShapedOreRecipe(output("openblocks_native:elevator_rotating_white",1),"WIW","WEW","WIW",'W',net.minecraft.init.Blocks.wool,'I',"ingotIron",'E',net.minecraft.init.Items.ender_pearl));
        for(int i=1;i<=16;i++)GameRegistry.addRecipe(new net.minecraftforge.oredict.ShapelessOreRecipe(output("openblocks_native:elevator_rotating_white",1),new ItemStack(LegacyMod.blocks[i]),"ingotIron","ingotIron"));
        // Armor stands do not exist in 1.7.10; use a wooden fence as the support.
        GameRegistry.addRecipe(output("openblocks_native:assistant_base",1),new Object[]{" I ","IAI"," I ",'I',ingredient("minecraft:iron_ingot",0),'A',ingredient("minecraft:fence",0)});
        GameRegistry.addRecipe(output("openblocks_native:beam",4),new Object[]{"III",'I',ingredient("minecraft:iron_ingot",0)});
        GameRegistry.addRecipe(output("openblocks_native:bear_trap",1),new Object[]{"I I","IPI","III",'I',ingredient("minecraft:iron_ingot",0),'P',ingredient("minecraft:stone_pressure_plate",0)});
        GameRegistry.addRecipe(output("openblocks_native:big_button",1),new Object[]{"SSS","SSS","SSS",'S',ingredient("minecraft:stone",0)});
        GameRegistry.addRecipe(output("openblocks_native:big_button_wood",1),new Object[]{"SSS","SSS","SSS",'S',ingredient("minecraft:planks",0)});
        GameRegistry.addRecipe(output("openblocks_native:block_breaker",1),new Object[]{"III","RPR","III",'I',ingredient("minecraft:iron_ingot",0),'R',ingredient("minecraft:redstone",0),'P',ingredient("minecraft:iron_pickaxe",0)});
        GameRegistry.addRecipe(output("openblocks_native:block_placer",1),new Object[]{"III","PDP","IRI",'I',ingredient("minecraft:iron_ingot",0),'P',ingredient("minecraft:piston",0),'D',ingredient("minecraft:dropper",0),'R',ingredient("minecraft:redstone",0)});
        GameRegistry.addRecipe(output("openblocks_native:canvas",8),new Object[]{"WWW","W W","WWW",'W',ingredient("minecraft:wool",0)});
        GameRegistry.addRecipe(output("openblocks_native:canvas_glass",8),new Object[]{"GGG","G G","GGG",'G',ingredient("minecraft:glass",0)});
        GameRegistry.addRecipe(output("openblocks_native:crane_engine",1),new Object[]{"IRI","IPI","IRI",'I',ingredient("minecraft:iron_ingot",0),'R',ingredient("minecraft:redstone",0),'P',ingredient("minecraft:piston",0)});
        GameRegistry.addRecipe(output("openblocks_native:crane_magnet",1),new Object[]{"I I","IRI"," I ",'I',ingredient("minecraft:iron_ingot",0),'R',ingredient("minecraft:redstone",0)});
        GameRegistry.addRecipe(output("openblocks_native:cursor",1),new Object[]{" GE"," IG","I  ",'G',ingredient("minecraft:gold_ingot",0),'E',ingredient("minecraft:ender_pearl",0),'I',ingredient("minecraft:iron_ingot",0)});
        GameRegistry.addRecipe(output("openblocks_native:dev_null",1),new Object[]{"OOO","OCO","OOO",'O',ingredient("minecraft:obsidian",0),'C',ingredient("minecraft:chest",0)});
        GameRegistry.addRecipe(output("openblocks_native:fan",1),new Object[]{" I ","IRI"," I ",'I',ingredient("minecraft:iron_ingot",0),'R',ingredient("minecraft:redstone",0)});
        GameRegistry.addRecipe(output("openblocks_native:glider_wing",1),new Object[]{"LLL","LSS","S  ",'L',ingredient("minecraft:leather",0),'S',ingredient("minecraft:stick",0)});
        GameRegistry.addRecipe(output("openblocks_native:hang_glider",1),new Object[]{"W W"," S ",'W',ingredient("openblocks_native:glider_wing",0),'S',ingredient("minecraft:stick",0)});
        GameRegistry.addRecipe(output("openblocks_native:heal",1),new Object[]{"GGG","GAG","GGG",'G',ingredient("minecraft:gold_ingot",0),'A',ingredient("minecraft:golden_apple",0)});
        GameRegistry.addRecipe(output("openblocks_native:item_dropper",1),new Object[]{"III","IDI","IRI",'I',ingredient("minecraft:iron_ingot",0),'D',ingredient("minecraft:dropper",0),'R',ingredient("minecraft:redstone",0)});
        GameRegistry.addRecipe(output("openblocks_native:ladder",1),new Object[]{"LLL","LTL","LLL",'L',ingredient("minecraft:stick",0),'T',ingredient("minecraft:trapdoor",0)});
        GameRegistry.addRecipe(output("openblocks_native:line",3),new Object[]{"SSS",'S',ingredient("minecraft:string",0)});
        GameRegistry.addRecipe(output("openblocks_native:map_controller",1),new Object[]{"IRI","RCR","IRI",'I',ingredient("minecraft:iron_ingot",0),'R',ingredient("minecraft:redstone",0),'C',ingredient("minecraft:compass",0)});
        GameRegistry.addRecipe(output("openblocks_native:map_memory",1),new Object[]{"PPP","PRP","PPP",'P',ingredient("minecraft:paper",0),'R',ingredient("minecraft:redstone",0)});
        GameRegistry.addRecipe(output("openblocks_native:paint_can",1),new Object[]{"I I","I I","III",'I',ingredient("minecraft:iron_ingot",0)});
        GameRegistry.addRecipe(output("openblocks_native:paint_mixer",1),new Object[]{"IRI","CBC","III",'I',ingredient("minecraft:iron_ingot",0),'R',ingredient("minecraft:redstone",0),'C',ingredient("minecraft:dye",6),'B',ingredient("minecraft:bucket",0)});
        GameRegistry.addRecipe(output("openblocks_native:paintbrush",1),new Object[]{" W","S ",'W',ingredient("minecraft:wool",0),'S',ingredient("minecraft:stick",0)});
        GameRegistry.addRecipe(output("openblocks_native:path",6),new Object[]{"GGG",'G',ingredient("minecraft:gravel",0)});
        GameRegistry.addRecipe(output("openblocks_native:pedometer",1),new Object[]{" R ","ICI"," R ",'R',ingredient("minecraft:redstone",0),'I',ingredient("minecraft:iron_ingot",0),'C',ingredient("minecraft:clock",0)});
        GameRegistry.addRecipe(output("openblocks_native:rope_ladder",4),new Object[]{"S S","SSS","S S",'S',ingredient("minecraft:string",0)});
        GameRegistry.addRecipe(output("openblocks_native:scaffolding",8),new Object[]{"SSS","S S","SSS",'S',ingredient("minecraft:stick",0)});
        GameRegistry.addRecipe(output("openblocks_native:sketching_pencil",1),new Object[]{"C","S",'C',ingredient("minecraft:coal",1),'S',ingredient("minecraft:stick",0)});
        GameRegistry.addRecipe(output("openblocks_native:slimalyzer",1),new Object[]{"SRS","RCR","SRS",'S',ingredient("minecraft:slime_ball",0),'R',ingredient("minecraft:redstone",0),'C',ingredient("minecraft:compass",0)});
        GameRegistry.addRecipe(output("openblocks_native:sponge",1),new Object[]{"SLS","LWL","SLS",'S',ingredient("minecraft:sponge",0),'L',ingredient("minecraft:slime_ball",0),'W',ingredient("minecraft:wool",0)});
        GameRegistry.addRecipe(output("openblocks_native:sponge_on_a_stick",1),new Object[]{"W","S",'W',ingredient("openblocks_native:sponge",0),'S',ingredient("minecraft:stick",0)});
        GameRegistry.addRecipe(output("openblocks_native:sprinkler",1),new Object[]{" I ","IBI"," R ",'I',ingredient("minecraft:iron_ingot",0),'B',ingredient("minecraft:bucket",0),'R',ingredient("minecraft:redstone",0)});
        GameRegistry.addRecipe(output("openblocks_native:squeegee",1),new Object[]{"LLL"," S ",'L',ingredient("minecraft:leather",0),'S',ingredient("minecraft:stick",0)});
        GameRegistry.addRecipe(output("openblocks_native:tank",1),new Object[]{"GIG","G G","GIG",'G',ingredient("minecraft:glass",0),'I',ingredient("minecraft:iron_ingot",0)});
        GameRegistry.addRecipe(output("openblocks_native:target",1),new Object[]{" S ","SRS"," I ",'S',ingredient("minecraft:stone",0),'R',ingredient("minecraft:redstone",0),'I',ingredient("minecraft:iron_ingot",0)});
        GameRegistry.addShapelessRecipe(output("openblocks_native:tasty_clay",1),new Object[]{ingredient("minecraft:clay_ball",0),ingredient("minecraft:sugar",0)});
        GameRegistry.addRecipe(output("openblocks_native:unprepared_stencil",1),new Object[]{"PPP","P P","PPP",'P',ingredient("minecraft:paper",0)});
        GameRegistry.addRecipe(output("openblocks_native:vacuum_hopper",1),new Object[]{"OEO","OHO"," O ",'O',ingredient("minecraft:obsidian",0),'E',ingredient("minecraft:ender_pearl",0),'H',ingredient("minecraft:hopper",0)});
        GameRegistry.addRecipe(output("openblocks_native:wrench",1),new Object[]{"I I"," I "," I ",'I',ingredient("minecraft:iron_ingot",0)});
        GameRegistry.addRecipe(output("openblocks_native:xp_bottler",1),new Object[]{"IGI","ITI","IRI",'I',ingredient("minecraft:iron_ingot",0),'G',ingredient("minecraft:glass_bottle",0),'T',ingredient("openblocks_native:tank",0),'R',ingredient("minecraft:redstone",0)});
        GameRegistry.addRecipe(output("openblocks_native:xp_drain",1),new Object[]{"III","IHI","III",'I',ingredient("minecraft:iron_bars",0),'H',ingredient("minecraft:hopper",0)});
        GameRegistry.addRecipe(output("openblocks_native:xp_shower",1),new Object[]{" I ","IBI"," I ",'I',ingredient("minecraft:iron_ingot",0),'B',ingredient("minecraft:bucket",0)});
    }
}

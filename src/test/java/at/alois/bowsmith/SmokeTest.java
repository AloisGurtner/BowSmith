package at.alois.bowsmith;

import org.mockbukkit.mockbukkit.MockBukkit;
import org.junit.jupiter.api.Test;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import static org.junit.jupiter.api.Assertions.*;

class SmokeTest {
    @Test void loadRecipesAndRecoverProgress() {
        var server=MockBukkit.mock();
        try {
            var plugin=MockBukkit.load(BowSmith.class);
            assertTrue(plugin.isEnabled());
            assertEquals(43,plugin.workshop.recipes.size());
            var copies=new Copies(plugin);
            for(var t:Template.values()){
                var bow=new ItemStack(Material.BOW);
                var slots=new Sockets(t.id()+",,,");
                slots.attach(0,2312.5,4);
                plugin.write(bow,slots);
                var item=plugin.socketItem(plugin.read(bow.clone()),0);
                assertEquals(2312.5,plugin.xp(item));
                assertEquals(t==Template.REAPER?4:0,plugin.souls(item));
                var recipe=server.getRecipe(Copies.key(plugin,t));
                if(t.legendary()){assertNull(recipe);continue;}
                assertNotNull(recipe);
                var grid=new ItemStack[9];
                for(int i=0;i<9;i++)grid[i]=new ItemStack(i==4?Material.valueOf(t.ingredient):i>=6?Material.DIAMOND_BLOCK:Material.DIAMOND);
                grid[1]=item;
                assertEquals(t,copies.validate(recipe,grid));
                assertEquals(0,plugin.xp(recipe.getResult()));
                grid[1]=new ItemStack(Material.NETHERITE_UPGRADE_SMITHING_TEMPLATE);
                assertNull(copies.validate(recipe,grid));
            }
        } finally { MockBukkit.unmock(); }
    }
}

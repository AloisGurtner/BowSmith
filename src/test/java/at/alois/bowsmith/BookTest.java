package at.alois.bowsmith;

import java.util.*;
import org.bukkit.Material;
import org.bukkit.inventory.*;
import org.junit.jupiter.api.*;
import org.mockbukkit.mockbukkit.MockBukkit;
import static org.junit.jupiter.api.Assertions.*;

class BookTest {
    BowSmith plugin;
    CopyBook book;
    @BeforeEach void setup(){
        MockBukkit.mock();
        plugin=MockBukkit.load(BowSmith.class);
        book=new CopyBook(plugin);
    }
    @AfterEach void close(){MockBukkit.unmock();}
    @Test void oldNamesMigrate(){
        for(String id:List.of("HARVEST","WHITE","RUBY:0","JADE:3")){
            var old=plugin.item(id).asQuantity(3);
            old.editMeta(m->{m.displayName(m.itemName());m.itemName(null);});
            var changed=plugin.translated(old);
            assertFalse(changed.getItemMeta().hasDisplayName());
            assertTrue(changed.getItemMeta().hasItemName());
            assertTrue(changed.isSimilar(plugin.item(id)));
            assertEquals(3,changed.getAmount());
        }
    }
    @Test void exactCrystals(){
        for(Gem gem:Gem.values())for(int q=0;q<3;q++){
            var r=(ShapelessRecipe)org.bukkit.Bukkit.getRecipe(plugin.workshop.key(gem,q));
            var choices=r.getChoiceList();
            assertEquals(2+Gem.COST[q],choices.size());
            for(var c:choices){
                var item=c.getItemStack();
                assertFalse(item.getItemMeta().hasDisplayName());
                assertTrue(item.getItemMeta().hasItemName());
                assertFalse(c.test(new ItemStack(item.getType())));
            }
        }
    }
    @Test void everyEffectMatchesOnlyItself(){
        for(Template t:Template.values()){
            if(t.legendary())continue;
            var input=new ItemStack[]{new ItemStack(Material.NETHERITE_UPGRADE_SMITHING_TEMPLATE),
                new ItemStack(Material.BRICK),plugin.item("SONIC"),plugin.templateItem(t.id(),7321,0).asQuantity(2),
                new ItemStack(Material.valueOf(t.ingredient)),new ItemStack(Material.DIAMOND_BLOCK,7),new ItemStack(Material.DIAMOND,4)};
            var plan=book.plan(t,input,new ItemStack[9]);
            assertTrue(plan.ready());
            assertEquals(t.id(),plugin.tag(plan.matrix()[1]));
            assertEquals(7321,plugin.xp(plan.matrix()[1]));
            assertEquals(1,plan.storage()[3].getAmount());
            assertEquals(4,plan.storage()[5].getAmount());
            assertEquals(7,input[5].getAmount());
            for(int i=0;i<3;i++)assertEquals(input[i],plan.storage()[i]);
            assertEquals(t,new Copies(plugin).validate(org.bukkit.Bukkit.getRecipe(Copies.key(plugin,t)),plan.matrix()));
        }
    }
    @Test void wrongEffectAndFullBag(){
        var input=new ItemStack[]{plugin.item("A"),new ItemStack(Material.DIAMOND_BLOCK,3),new ItemStack(Material.DIAMOND,4),new ItemStack(Material.WITHER_SKELETON_SKULL)};
        var grid=new ItemStack[9];
        var plan=book.plan(Template.HARVEST,input,grid);
        assertFalse(plan.ready());
        assertArrayEquals(input,plan.storage());
        grid[0]=new ItemStack(Material.DIRT);
        assertNull(book.plan(Template.HARVEST,input,grid));
        assertEquals(Material.DIRT,grid[0].getType());
    }
    @Test void noAutomaticUseOfNamedCrossbow(){
        var valuable=new ItemStack(Material.CROSSBOW);
        valuable.editMeta(m->m.displayName(net.kyori.adventure.text.Component.text("Personal")));
        var plan=book.plan(Template.PIERCE,new ItemStack[]{plugin.item("D"),valuable,new ItemStack(Material.DIAMOND_BLOCK,3),new ItemStack(Material.DIAMOND,4)},new ItemStack[9]);
        assertFalse(plan.ready());
        assertEquals(valuable,plan.storage()[1]);
    }
    @Test void existingGridAndSplitStacks(){
        var grid=new ItemStack[9];
        grid[1]=plugin.templateItem("HARVEST",5200,0);
        grid[3]=new ItemStack(Material.DIAMOND,4);
        var plan=book.plan(Template.HARVEST,new ItemStack[]{new ItemStack(Material.DIAMOND_BLOCK,3),new ItemStack(Material.WITHER_SKELETON_SKULL)},grid);
        assertTrue(plan.ready());
        assertEquals(5200,plugin.xp(plan.matrix()[1]));
        assertTrue(Arrays.stream(plan.storage()).allMatch(Objects::isNull));
        assertEquals(4,grid[3].getAmount());
    }

    RecipeChoice[] orange(int size){
        var recipe=new ShapelessRecipe(org.bukkit.NamespacedKey.minecraft("orange_dye_from_red_yellow"),
            new ItemStack(Material.ORANGE_DYE,2));
        recipe.addIngredient(Material.RED_DYE).addIngredient(Material.YELLOW_DYE);
        return VanillaBook.layout(recipe,size);
    }
    @Test void noDyeFromCrystals(){
        for(int size:new int[]{4,9}){
            var grid=new ItemStack[size];
            grid[0]=new ItemStack(Material.STICK);
            var input=new ItemStack[]{plugin.item("RUBY:0"),plugin.item("TOPAZ:2")};
            assertTrue(VanillaBook.conflicts(plugin,orange(size),input));
            var plan=VanillaBook.place(plugin,orange(size),input,grid,false);
            assertFalse(plan.ready());
            assertArrayEquals(input,plan.storage());
            assertArrayEquals(grid,plan.matrix());
            assertFalse(VanillaBook.conflicts(plugin,orange(size),new ItemStack[]{plugin.item("WHITE")}));
        }
    }
    @Test void mixedDyesAndGems(){
        var input=new ItemStack[]{plugin.item("RUBY:0"),plugin.item("TOPAZ:0"),
            new ItemStack(Material.RED_DYE,7),new ItemStack(Material.YELLOW_DYE,3)};
        for(boolean all:new boolean[]{false,true}){
            var plan=VanillaBook.place(plugin,orange(9),input,new ItemStack[9],all);
            assertTrue(plan.ready());
            for(int i=0;i<2;i++){
                assertEquals(input[i],plan.storage()[i]);
                assertEquals(new ItemStack(input[i+2].getType(),all?3:1),plan.matrix()[i]);
            }
            assertEquals(all?4:6,plan.storage()[2].getAmount());
            assertEquals(7,input[2].getAmount());
        }
    }
    @Test void preserveFullBagAndGrid(){
        var input=new ItemStack[]{new ItemStack(Material.RED_DYE,7),new ItemStack(Material.YELLOW_DYE,3)};
        var grid=new ItemStack[4];
        grid[0]=plugin.item("RUBY:3");
        assertTrue(VanillaBook.conflicts(plugin,orange(4),grid));
        assertNull(VanillaBook.place(plugin,orange(4),input,grid,false));
        assertEquals(7,input[0].getAmount());
        assertEquals(plugin.item("RUBY:3"),grid[0]);
    }
    @Test void shapedBricksIgnoreTemplates(){
        var r=new ShapedRecipe(org.bukkit.NamespacedKey.minecraft("flower_pot"),new ItemStack(Material.FLOWER_POT));
        r.shape("B B"," B ").setIngredient('B',Material.BRICK);
        var cells=VanillaBook.layout(r,9);
        var input=new ItemStack[]{plugin.item("HARVEST"),new ItemStack(Material.BRICK,3)};
        assertTrue(VanillaBook.conflicts(plugin,cells,input));
        var plan=VanillaBook.place(plugin,cells,input,new ItemStack[9],false);
        assertEquals(input[0],plan.storage()[0]);
        for(int i:new int[]{0,2,4})assertEquals(new ItemStack(Material.BRICK),plan.matrix()[i]);
        assertNull(plan.matrix()[1]);
    }
}

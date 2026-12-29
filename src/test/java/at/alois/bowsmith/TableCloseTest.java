package at.alois.bowsmith;

import org.bukkit.Material;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import static org.junit.jupiter.api.Assertions.*;

class TableCloseTest {
    @Test void shiftThenCloseRefreshesWithoutRollingBackRealItems() {
        var server=MockBukkit.mock();
        try {
            var plugin=MockBukkit.load(BowSmith.class);
            var player=new PlayerMock(server,"Archer") {
                int refreshes;
                @Override public void updateInventory() { refreshes++; }
            };
            server.addPlayer(player);
            try {
            plugin.openTable(player);
            var view=player.getOpenInventory();
            assertEquals(27,view.getTopInventory().getSize());
            for(int i=0;i<27;i++) {
                var click=new InventoryClickEvent(view,InventoryType.SlotType.CONTAINER,i,
                    ClickType.SHIFT_LEFT,InventoryAction.MOVE_TO_OTHER_INVENTORY);
                plugin.click(click);
                assertTrue(click.isCancelled());
            }
            int before=player.refreshes;
            player.closeInventory();
            assertEquals(before,player.refreshes);
            assertTrue(player.getInventory().isEmpty());
            var real=new ItemStack(Material.GRAY_STAINED_GLASS_PANE,3);
            player.getInventory().setItem(2,real.clone());
            server.getScheduler().performOneTick();
            assertEquals(before+1,player.refreshes);
            assertEquals(real,player.getInventory().getItem(2));
            } finally { player.disconnect(); }
        } finally { MockBukkit.unmock(); }
    }
}

package com.sajhastock;

import com.sajhastock.entity.*;
import com.sajhastock.entity.StockEntry.Action;
import com.sajhastock.enums.Role;
import com.sajhastock.service.InventoryService;
import com.sajhastock.controller.OperationsController;
import com.sajhastock.security.AppUserDetails;
import com.sajhastock.service.InventoryService.Change;
import com.sajhastock.util.ApiException;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class InventoryTests {
    @Autowired EntityManager db;
    @Autowired InventoryService inventory;
    @Autowired OperationsController operations;

    @org.springframework.security.test.context.support.WithMockUser(roles="SHOP_OWNER")
    @Test void transferMovesStockOnce() {
        var seller=new AppUserDetails(db.find(User.class,owner));
        var buyerId=shop("neighbour");
        var buyer=new AppUserDetails(db.find(User.class,buyerId));
        var line=new OperationsController.Line(product,BigDecimal.TEN,BigDecimal.ONE);
        operations.receive(seller,new OperationsController.Invoice("invoice 1",java.util.List.of(line)));
        operations.offer(seller,line);
        var offers=(java.util.List<?>)operations.overview(buyer).get("offers");
        var id=(Long)((java.util.Map<?,?>)offers.get(0)).get("id");
        operations.change(buyer,id,"request");
        operations.change(seller,id,"complete");
        assertEquals(10,inventory.read(buyerId).items().get(0).balance().intValueExact());
        assertEquals(0,inventory.read(owner).items().get(0).balance().intValueExact());
        assertThrows(ApiException.class,()->operations.change(seller,id,"complete"));
    }
    @Autowired com.sajhastock.service.CounterService counter;

    @Test void retrySaleOnlyDeductsOnce() {
        save(Action.COUNT, 10, null);
        var sale = new com.fasterxml.jackson.databind.ObjectMapper().createObjectNode();
        sale.put("kind", "sale").put("key", "demo-test-123");
        sale.putArray("lines").addObject().put("id", product).put("qty", 3);
        counter.append(owner, sale);
        counter.append(owner, sale);
        assertEquals(1, counter.list(owner).size());
        assertEquals(7, inventory.read(owner).items().get(0).balance().intValueExact());
    }
    Long owner, product;

    Long shop(String name) {
        var user = new User(name+"@example.com", "test", name, Role.SHOP_OWNER);
        db.persist(user);
        var shop = new Shop();
        shop.setName(name);
        shop.setOwner(user);
        db.persist(shop);
        return user.getId();
    }

    @BeforeEach void setup() {
        owner = shop("first");
        var rice = new Product("Rice", "Staples", "KG", 50);
        db.persist(rice);
        product = rice.getId();
    }

    Long save(Action action, int qty, Long previous) {
        return inventory.recordChange(owner, new Change(product, action, BigDecimal.valueOf(qty),
                BigDecimal.ONE, 3, previous)).id();
    }

    @Test void ledgerIsScopedToOwner() {
        var opening = save(Action.COUNT, 10, null);
        var sale = save(Action.SALE, 4, opening);
        var waste = save(Action.WASTE, 1, sale);
        save(Action.RECEIVE, 2, waste);
        var data = inventory.read(owner);
        assertEquals(4, data.history().size());
        assertEquals(1, data.items().size());
        assertEquals(7, data.items().get(0).balance().intValueExact());
        var other = inventory.read(shop("second"));
        assertTrue(other.items().isEmpty() && other.history().isEmpty());
    }

    @Test void rejectsStaleCount() {
        save(Action.COUNT, 5, null);
        assertThrows(ApiException.class, () -> save(Action.COUNT, 3, null));
    }

    @Test void rejectsOverselling() {
        var id = save(Action.COUNT, 2, null);
        assertThrows(ApiException.class, () -> save(Action.SALE, 3, id));
    }
}

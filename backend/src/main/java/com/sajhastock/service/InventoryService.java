package com.sajhastock.service;

import com.sajhastock.entity.*;
import com.sajhastock.entity.StockEntry.Action;
import com.sajhastock.util.ApiException;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class InventoryService {
    @PersistenceContext private EntityManager db;

    public record Change(@NotNull Long productId, @NotNull Action action,
                         @NotNull @PositiveOrZero @Digits(integer=9, fraction=3) BigDecimal quantity,
                         @NotNull @PositiveOrZero @Digits(integer=7, fraction=3) BigDecimal dailyDemand,
                         @Min(1) @Max(90) int leadDays, Long previousId) {}

    public record Entry(Long id, Long productId, Action action, BigDecimal quantity,
                        BigDecimal balance, BigDecimal dailyDemand, int leadDays, Instant time) {
        static Entry from(StockEntry e) {
            return new Entry(e.getId(), e.getProduct().getId(), e.getAction(), e.getQuantity(),
                    e.getBalance(), e.getDailyDemand(), e.getLeadDays(), e.getCreatedAt());
        }
    }

    public record Inventory(List<Entry> items, List<Entry> history) {}

    @Transactional(readOnly=true)
    public Inventory read(Long owner) {
        var items = db.createQuery("""
                select e from StockEntry e where e.id in
                (select max(s.id) from StockEntry s where s.shop.owner.id=:owner group by s.product.id)
                """, StockEntry.class).setParameter("owner", owner).getResultList();
        var recent = db.createQuery("""
                select e from StockEntry e where e.shop.owner.id=:owner order by e.id desc
                """, StockEntry.class).setParameter("owner", owner).setMaxResults(30).getResultList();
        return new Inventory(items.stream().map(Entry::from).toList(), recent.stream().map(Entry::from).toList());
    }

    public Entry recordChange(Long owner, Change change) {
        // Serialize updates even for the very first count of a product.
        var shop = db.createQuery("select s from Shop s where s.owner.id=:owner", Shop.class)
                .setParameter("owner", owner).setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getResultStream().findFirst().orElseThrow(() -> ApiException.notFound("Shop"));
        var product = db.find(Product.class, change.productId());
        if (product == null) throw ApiException.notFound("Product");
        var last = db.createQuery("""
                select e from StockEntry e where e.shop=:shop and e.product=:product order by e.id desc
                """, StockEntry.class).setParameter("shop", shop).setParameter("product", product)
                .setMaxResults(1).getResultStream().findFirst().orElse(null);
        if (!java.util.Objects.equals(last == null ? null : last.getId(), change.previousId()))
            throw ApiException.conflict("Stock changed. Refresh and check the latest count.");
        if (change.action() != Action.COUNT && (last == null || change.quantity().signum() <= 0))
            throw ApiException.badRequest("Set opening stock first and enter a positive quantity.");
        var balance = switch (change.action()) {
            case COUNT -> change.quantity();
            case RECEIVE -> last.getBalance().add(change.quantity());
            case SALE, WASTE, TRANSFER_OUT -> last.getBalance().subtract(change.quantity());
        };
        if (balance.signum() < 0) throw ApiException.badRequest("Quantity exceeds available stock.");
        var entry = new StockEntry();
        entry.setShop(shop);
        entry.setProduct(product);
        entry.setAction(change.action());
        entry.setQuantity(change.quantity());
        entry.setBalance(balance);
        entry.setDailyDemand(change.dailyDemand());
        entry.setLeadDays(change.leadDays());
        db.persist(entry);
        return Entry.from(entry);
    }
}

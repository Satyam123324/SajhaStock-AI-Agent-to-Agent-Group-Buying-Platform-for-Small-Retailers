package com.sajhastock.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sajhastock.entity.*;
import com.sajhastock.util.ApiException;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CounterService {
    @PersistenceContext private EntityManager db;
    private final InventoryService inventory;
    private final ObjectMapper mapper;

    @Transactional(readOnly=true)
    public List<JsonNode> list(Long owner) {
        return db.createQuery("select e.payload from CounterEvent e where e.shop.owner.id=:id order by e.id", String.class)
                .setParameter("id", owner).getResultList().stream().map(value -> {
                    try { return mapper.readTree(value); }
                    catch (JsonProcessingException ex) { throw new IllegalStateException(ex); }
                }).toList();
    }

    @Transactional
    public void append(Long owner, JsonNode body) {
        String key = body.path("key").asText("");
        String kind = body.path("kind").asText("");
        if (!key.matches("[a-zA-Z0-9-]{8,64}") || body.toString().length() > 32000 ||
                !Set.of("sale","expense","payment","batch").contains(kind))
            throw ApiException.badRequest("Invalid counter entry");
        Shop shop = db.createQuery("select s from Shop s where s.owner.id=:id", Shop.class)
                .setParameter("id", owner).setLockMode(LockModeType.PESSIMISTIC_WRITE).getSingleResult();
        var existing = db.createQuery("select e.payload from CounterEvent e where e.shop=:shop and e.eventKey=:key", String.class)
                .setParameter("shop", shop).setParameter("key", key).getResultList();
        if (!existing.isEmpty()) {
            if (!existing.get(0).equals(body.toString())) throw ApiException.conflict("Entry identifier reused");
            return;
        }
        if (kind.equals("sale")) {
            var lines = body.path("lines");
            if (!lines.isArray() || lines.isEmpty() || lines.size() > 100)
                throw ApiException.badRequest("Invalid basket");
            var stock = inventory.read(owner).items();
            for (var line : lines) {
                var item = stock.stream().filter(i -> i.productId() == line.path("id").asLong()).findFirst()
                        .orElseThrow(() -> ApiException.badRequest("Count this product in Stock first"));
                BigDecimal qty = line.path("qty").decimalValue();
                if (qty.signum() <= 0 || qty.scale() > 3 || qty.compareTo(BigDecimal.valueOf(999999999)) > 0)
                    throw ApiException.badRequest("Invalid sale quantity");
                inventory.recordChange(owner, new InventoryService.Change(item.productId(), StockEntry.Action.SALE,
                        qty, item.dailyDemand(), item.leadDays(), item.id()));
            }
        }
        var event = new CounterEvent();
        event.setShop(shop);
        event.setEventKey(key);
        event.setPayload(body.toString());
        db.persist(event);
    }
}

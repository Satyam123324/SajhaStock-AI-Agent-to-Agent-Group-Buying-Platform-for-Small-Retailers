package com.sajhastock.controller;

import com.sajhastock.entity.*;
import com.sajhastock.enums.NotificationType;
import com.sajhastock.repository.ShopRepository;
import com.sajhastock.security.AppUserDetails;
import com.sajhastock.service.*;
import com.sajhastock.util.*;
import jakarta.persistence.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/operations")
@PreAuthorize("hasRole('SHOP_OWNER')")
@RequiredArgsConstructor
@Transactional
public class OperationsController {
    private final JdbcTemplate sql;
    private final ShopRepository shops;
    private final InventoryService stock;
    private final NotificationService notifications;
    @PersistenceContext private EntityManager em;

    public record Line(@NotNull Long product, @NotNull @Positive @Digits(integer=9,fraction=3) BigDecimal quantity,
                       @NotNull @PositiveOrZero @Digits(integer=9,fraction=2) BigDecimal cost) {}
    public record Invoice(@NotBlank @Size(max=120) String reference,
                          @NotEmpty @Size(max=100) List<@NotNull @Valid Line> lines) {}
    public record Pin(String name, String kind, double lat, double lng) {}
    private Shop mine(AppUserDetails me) {
        return shops.findByOwnerId(me.getUser().getId()).orElseThrow(()->ApiException.notFound("Shop"));
    }
    private double rounded(double value) { return Math.round(value*100)/100.0; }
    private boolean nearby(Shop a, Shop b) {
        return GeoUtil.distanceKm(a.getLatitude(),a.getLongitude(),b.getLatitude(),b.getLongitude())<=15;
    }
    private void move(Shop shop, Long product, BigDecimal qty, boolean receiving) {
        Long owner = shop.getOwner().getId();
        var current = stock.read(owner).items().stream().filter(i->i.productId().equals(product)).findFirst();
        if (!receiving && current.isEmpty()) throw ApiException.badRequest("Count this product first");
        var action = !receiving ? StockEntry.Action.TRANSFER_OUT :
                current.isPresent() ? StockEntry.Action.RECEIVE : StockEntry.Action.COUNT;
        stock.recordChange(owner,new InventoryService.Change(product,action,qty,
                current.map(InventoryService.Entry::dailyDemand).orElse(BigDecimal.ZERO),
                current.map(InventoryService.Entry::leadDays).orElse(3),
                current.map(InventoryService.Entry::id).orElse(null)));
    }

    @PostMapping("/import")
    public void receive(@AuthenticationPrincipal AppUserDetails me,@Valid @RequestBody Invoice invoice) {
        var shop=mine(me);
        em.lock(shop,LockModeType.PESSIMISTIC_WRITE);
        String ref=invoice.reference().strip().toLowerCase(Locale.ROOT);
        if (sql.queryForObject("select count(*) from stock_imports where shop=? and reference=?",Long.class,shop.getId(),ref)>0)
            throw ApiException.conflict("Already received this invoice");
        sql.update("insert into stock_imports(shop,reference) values(?,?)",shop.getId(),ref);
        Set<Long> seen=new HashSet<>();
        for (var line:invoice.lines()) {
            if (!seen.add(line.product())) throw ApiException.badRequest("Combine duplicate product rows");
            move(shop,line.product(),line.quantity(),true);
            sql.update("insert into stock_import_lines values(?,?,?,?,?)",shop.getId(),ref,line.product(),line.quantity(),line.cost());
        }
    }

    @PostMapping("/offers")
    public void offer(@AuthenticationPrincipal AppUserDetails me,@RequestBody @Valid Line line) {
        var shop=mine(me);
        var item=stock.read(me.getUser().getId()).items().stream().filter(i->i.productId().equals(line.product()))
                .findFirst().orElseThrow(()->ApiException.badRequest("Count stock first"));
        if(item.balance().compareTo(line.quantity())<0) throw ApiException.badRequest("Insufficient stock");
        sql.update("insert into shop_offers(seller,product,quantity,price,state) values(?,?,?,?,'OPEN')",
                shop.getId(),line.product(),line.quantity(),line.cost());
    }

    @PostMapping("/offers/{id}/{action}")
    public void change(@AuthenticationPrincipal AppUserDetails me,@PathVariable Long id,@PathVariable String action) {
        var shop=mine(me);
        var rows=sql.queryForList("select * from shop_offers where id=? for update",id);
        if(rows.isEmpty()) throw ApiException.notFound("Offer");
        var row=rows.get(0);
        var seller=shops.findById((Long)row.get("seller")).orElseThrow();
        String state=(String)row.get("state");
        boolean own=shop.getId().equals(seller.getId());
        if(action.equals("request") && !own && nearby(shop,seller) && state.equals("OPEN")) {
            sql.update("update shop_offers set state='REQUESTED',buyer=? where id=?",shop.getId(),id);
            notifications.notify(seller.getOwner(),NotificationType.POOL_UPDATE,shop.getName()+" requested offer #"+id,"/app/studio?tab=map");
        } else if(action.equals("cancel") && own && Set.of("OPEN","REQUESTED").contains(state)) {
            sql.update("update shop_offers set state='CANCELLED' where id=?",id);
        } else if(action.equals("release") && shop.getId().equals(row.get("buyer")) && state.equals("REQUESTED")) {
            sql.update("update shop_offers set state='OPEN',buyer=null where id=?",id);
        } else if(action.equals("complete") && own && state.equals("REQUESTED")) {
            var buyer=shops.findById((Long)row.get("buyer")).orElseThrow();
            for(var s:List.of(buyer,seller).stream().sorted(Comparator.comparing(Shop::getId)).toList())
                em.lock(s,LockModeType.PESSIMISTIC_WRITE);
            Long product=(Long)row.get("product");
            BigDecimal qty=(BigDecimal)row.get("quantity");
            move(seller,product,qty,false);
            move(buyer,product,qty,true);
            sql.update("update shop_offers set state='DONE' where id=?",id);
            notifications.notify(buyer.getOwner(),NotificationType.POOL_UPDATE,"Stock received from "+seller.getName(),"/app/inventory");
        } else throw ApiException.conflict("Offer unavailable. Refresh to see its status.");
    }

    @GetMapping
    @Transactional(readOnly=true)
    public Map<String,Object> overview(@AuthenticationPrincipal AppUserDetails me) {
        var shop=mine(me);
        var pins=new ArrayList<Pin>();
        pins.add(new Pin(shop.getName(),"You",shop.getLatitude(),shop.getLongitude()));
        for(var w:em.createQuery("from Wholesaler",Wholesaler.class).getResultList())
            if(GeoUtil.distanceKm(shop.getLatitude(),shop.getLongitude(),w.getLatitude(),w.getLongitude())<=w.getServiceRadiusKm())
                pins.add(new Pin(w.getName(),"Supplier",rounded(w.getLatitude()),rounded(w.getLongitude())));
        for(var p:em.createQuery("from Pool",Pool.class).getResultList())
            if(Set.of("OPEN","THRESHOLD_MET","NEGOTIATING").contains(p.getStatus().name()) &&
                GeoUtil.distanceKm(shop.getLatitude(),shop.getLongitude(),p.getCentroidLatitude(),p.getCentroidLongitude())<=15)
                pins.add(new Pin(p.getProduct().getName()+" #"+p.getId(),"Pool",rounded(p.getCentroidLatitude()),rounded(p.getCentroidLongitude())));
        var offers=sql.queryForList("select * from shop_offers where state='OPEN' or seller=? or buyer=? order by id desc",shop.getId(),shop.getId());
        offers.removeIf(row->{
            var seller=shops.findById((Long)row.get("seller")).orElseThrow();
            boolean own=shop.getId().equals(seller.getId());
            if(!own && !nearby(shop,seller)) return true;
            if(!own && row.get("state").equals("OPEN"))
                pins.add(new Pin(seller.getName(),"Shop",rounded(seller.getLatitude()),rounded(seller.getLongitude())));
            row.put("own",own);
            row.put("seller",seller.getName());
            if(row.get("buyer")!=null) row.put("buyer",shops.findById((Long)row.get("buyer")).orElseThrow().getName());
            return false;
        });
        var runs=em.createQuery("""
            select distinct d from Delivery d join d.pool.orders o where o.shop=:shop and o.status<>com.sajhastock.enums.OrderStatus.CANCELLED
            """, Delivery.class).setParameter("shop",shop).getResultList();
        for (var run:runs) {
            if (run.getStatus()==com.sajhastock.enums.DeliveryStatus.OUT_FOR_DELIVERY && run.getSharedAt()!=null &&
                    run.getSharedAt().isAfter(java.time.Instant.now().minusSeconds(900))) {
                pins.add(new Pin("Delivery #"+run.getPool().getId()+" · "+run.getSharedAt().toString().substring(11,16)+" UTC",
                        "Delivery",run.getSharedLat(),run.getSharedLng()));
            }
        }
        var deliveries=runs.stream()
            .map(d->Map.of("pool",d.getPool().getId(),"name",d.getPool().getProduct().getName(),"status",d.getStatus().name())).toList();
        var imports=sql.queryForList("select reference,product,quantity,cost from stock_import_lines where shop=?",shop.getId());
        return Map.of("pins",pins,"offers",offers,"deliveries",deliveries,"imports",imports);
    }
}

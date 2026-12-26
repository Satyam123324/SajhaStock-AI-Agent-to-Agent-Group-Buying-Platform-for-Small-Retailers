package com.sajhastock.bootstrap;

import com.sajhastock.dto.OrderDtos.CreateOrderRequest;
import com.sajhastock.entity.*;
import com.sajhastock.enums.Role;
import com.sajhastock.repository.*;
import com.sajhastock.service.OrderService;
import com.sajhastock.service.TrustScoreService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seeds a realistic demo dataset on first boot (idempotent — skips if users already exist):
 * an admin, a delivery partner, a product catalog, three competing wholesalers with offerings,
 * five kirana shops around Jaipur with varied trust tiers, and enough sample orders to form an
 * already-negotiated pool plus a couple of open ones. This makes every screen populated on launch.
 * Disabled under the "test" profile so integration tests start from a clean slate.
 */
@Component
@Order(1)
@Profile("!test")
public class DataSeeder implements CommandLineRunner {

    @org.springframework.beans.factory.annotation.Value("${sajhastock.sample-accounts:true}")
    private boolean samples;

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository userRepository;
    private final ShopRepository shopRepository;
    private final WholesalerRepository wholesalerRepository;
    private final ProductRepository productRepository;
    private final WholesalerProductRepository wpRepository;
    private final PasswordEncoder encoder;
    private final TrustScoreService trustScoreService;
    private final OrderService orderService;

    public DataSeeder(UserRepository userRepository, ShopRepository shopRepository,
                      WholesalerRepository wholesalerRepository, ProductRepository productRepository,
                      WholesalerProductRepository wpRepository, PasswordEncoder encoder,
                      TrustScoreService trustScoreService, OrderService orderService) {
        this.userRepository = userRepository;
        this.shopRepository = shopRepository;
        this.wholesalerRepository = wholesalerRepository;
        this.productRepository = productRepository;
        this.wpRepository = wpRepository;
        this.encoder = encoder;
        this.trustScoreService = trustScoreService;
        this.orderService = orderService;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (productRepository.count() > 0 || userRepository.count() > 0) {
            log.info("Data already present — skipping seed.");
            return;
        }
        log.info("Setting up the SajhaStock catalog");

        // ---- Platform staff ----
        if (samples) {
            createUser("admin@sajhastock.in", "admin123", "Platform Admin", Role.ADMIN);
            createUser("delivery@sajhastock.in", "delivery123", "Ravi (Delivery)", Role.DELIVERY_PARTNER);
        }

        // ---- Catalog ----
        Product sugar = product("Sugar", "Staples", "KG", 45);
        Product oil = product("Cooking Oil", "Oils", "L", 140);
        Product biscuits = product("Biscuits", "FMCG", "PACKET", 10);
        Product rice = product("Rice", "Staples", "KG", 60);
        Product atta = product("Wheat Flour", "Staples", "KG", 40);
        product("Tea", "Beverages", "KG", 300);
        product("Salt", "Staples", "KG", 20);
        product("Pulses", "Staples", "KG", 120);
        product("Detergent", "FMCG", "PACKET", 120);
        product("Milk Powder", "FMCG", "KG", 320);

        // ---- Wholesalers (agents with different personas) ----
        Wholesaler w1 = wholesaler("mahalaxmi@sajhastock.in", "Mahalaxmi Distributors",
                "Jaipur", 26.9124, 75.7873, 0.30);
        Wholesaler w2 = wholesaler("shreeram@sajhastock.in", "Shree Ram Wholesale",
                "Jaipur", 26.9500, 75.8200, 0.60);
        Wholesaler w3 = wholesaler("bharat@sajhastock.in", "Bharat Trading Co.",
                "Jaipur", 26.8700, 75.7500, 0.45);

        // Offerings: (base price below retail, max discount, volume unlocking max discount)
        offering(w1, sugar, 38, 0.18, 400);
        offering(w1, oil, 122, 0.15, 300);
        offering(w1, rice, 51, 0.16, 500);
        offering(w1, atta, 33, 0.15, 500);
        offering(w1, biscuits, 8.2, 0.20, 1500);

        offering(w2, sugar, 37, 0.20, 450);
        offering(w2, oil, 119, 0.16, 320);
        offering(w2, rice, 52, 0.15, 480);
        offering(w2, atta, 34, 0.14, 520);
        offering(w2, biscuits, 8.0, 0.22, 1600);

        offering(w3, sugar, 39, 0.17, 380);
        offering(w3, oil, 121, 0.15, 300);
        offering(w3, rice, 50, 0.17, 520);
        offering(w3, atta, 32.5, 0.16, 500);
        offering(w3, biscuits, 8.4, 0.19, 1400);

        if (!samples) return;
        // ---- Shops (varied trust) ----
        Shop shopA = shop("anand@sajhastock.in", "Anand Kirana Store", "Jaipur", 26.9200, 75.7900, "Staples,FMCG");
        Shop shopB = shop("gupta@sajhastock.in", "Gupta General Store", "Jaipur", 26.9150, 75.8000, "Staples,Oils");
        Shop shopC = shop("sharma@sajhastock.in", "Sharma Provision", "Jaipur", 26.9050, 75.7800, "Staples");
        Shop shopD = shop("verma@sajhastock.in", "Verma Super Bazar", "Jaipur", 26.9300, 75.8100, "FMCG,Beverages");
        Shop shopE = shop("khan@sajhastock.in", "Khan Kirana", "Jaipur", 26.8900, 75.7700, "Staples,Oils");

        // Build trust history so tiers vary (Anand=Trusted, Gupta=Reliable, others=Probation).
        for (int i = 0; i < 6; i++) trustScoreService.onFulfilled(shopA);
        for (int i = 0; i < 2; i++) trustScoreService.onFulfilled(shopB);
        trustScoreService.onPaymentOnTime(shopC);

        // ---- Sample orders ----
        // Sugar pool crosses the 100-unit threshold -> auto-negotiates and confirms on boot.
        orderService.createFromText(shopA.getOwner().getId(), new CreateOrderRequest("Sugar", 45, "KG", 6, null));
        orderService.createFromText(shopB.getOwner().getId(), new CreateOrderRequest("Sugar", 35, "KG", 6, null));
        orderService.createFromText(shopC.getOwner().getId(), new CreateOrderRequest("Sugar", 30, "KG", 6, null));

        // Cooking Oil pool stays OPEN (below threshold) to show a forming pool.
        orderService.createFromText(shopB.getOwner().getId(), new CreateOrderRequest("Cooking Oil", 20, "L", 5, null));
        orderService.createFromText(shopE.getOwner().getId(), new CreateOrderRequest("Cooking Oil", 25, "L", 5, null));

        // A lone Rice order — a pool of one, waiting for neighbours.
        orderService.createFromText(shopD.getOwner().getId(), new CreateOrderRequest("Rice", 40, "KG", 7, null));

        log.info("Seed complete: {} users, {} products, {} wholesalers, {} shops.",
                userRepository.count(), productRepository.count(),
                wholesalerRepository.count(), shopRepository.count());
        log.info("Demo logins — admin@sajhastock.in/admin123, anand@sajhastock.in/shop123, "
                + "mahalaxmi@sajhastock.in/whole123, delivery@sajhastock.in/delivery123");
    }

    // ---- helpers ----

    private User createUser(String email, String pass, String name, Role role) {
        User u = new User(email, encoder.encode(pass), name, role);
        return userRepository.save(u);
    }

    private Product product(String name, String category, String unit, double retail) {
        return productRepository.save(new Product(name, category, unit, retail));
    }

    private Wholesaler wholesaler(String email, String name, String city,
                                  double lat, double lng, double aggressiveness) {
        User u = samples ? createUser(email, "whole123", name + " (Owner)", Role.WHOLESALER) : null;
        Wholesaler w = new Wholesaler(u, name, lat, lng);
        w.setCity(city);
        w.setServiceRadiusKm(30);
        w.setAggressiveness(aggressiveness);
        w.setRating(4.0 + Math.random());
        return wholesalerRepository.save(w);
    }

    private void offering(Wholesaler w, Product p, double base, double maxDisc, double volForMax) {
        wpRepository.save(new WholesalerProduct(w, p, base, maxDisc, volForMax));
    }

    private Shop shop(String email, String name, String city, double lat, double lng, String interests) {
        User u = createUser(email, "shop123", name + " (Owner)", Role.SHOP_OWNER);
        Shop s = new Shop(u, name, lat, lng);
        s.setCity(city);
        s.setInterests(interests);
        s = shopRepository.save(s);
        trustScoreService.recordEvent(s, 0, "Shop registered — starting on probation");
        return s;
    }
}

package com.sajhastock.service;

import com.sajhastock.dto.OrderDtos.*;
import com.sajhastock.entity.*;
import com.sajhastock.enums.OrderStatus;
import com.sajhastock.repository.*;
import com.sajhastock.util.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Handles order intake (text + simulated voice), editing, cancellation, and recurring templates.
 * After an order is submitted it is handed to the {@link PoolingService} for matching.
 */
@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final ShopRepository shopRepository;
    private final RecurringOrderTemplateRepository templateRepository;
    private final NlpOrderParser parser;
    private final PoolingService poolingService;
    private final TrustScoreService trustScoreService;

    public OrderService(OrderRepository orderRepository, ProductRepository productRepository,
                        ShopRepository shopRepository, RecurringOrderTemplateRepository templateRepository,
                        NlpOrderParser parser, PoolingService poolingService,
                        TrustScoreService trustScoreService) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.shopRepository = shopRepository;
        this.templateRepository = templateRepository;
        this.parser = parser;
        this.poolingService = poolingService;
        this.trustScoreService = trustScoreService;
    }

    // ---- Voice intake ----

    /** Parses a transcript into preview lines without persisting anything. */
    public VoiceParseResponse previewVoice(VoiceOrderRequest req) {
        return new VoiceParseResponse(req.transcript(), parser.parse(req.transcript()));
    }

    /** Parses a transcript and creates one order per recognised line. */
    @Transactional
    public List<OrderDto> createFromVoice(Long userId, VoiceOrderRequest req) {
        Shop shop = requireShop(userId);
        List<ParsedLine> lines = parser.parse(req.transcript());
        if (lines.stream().noneMatch(ParsedLine::recognized)) {
            throw ApiException.badRequest(
                    "Could not understand any product in: \"" + req.transcript() + "\". Try e.g. \"50kg sugar and 20L oil\".");
        }
        return lines.stream()
                .filter(ParsedLine::recognized)
                .map(l -> {
                    Product product = productRepository.findByNameIgnoreCase(l.matchedProduct())
                            .orElseThrow(() -> ApiException.notFound("Product " + l.matchedProduct()));
                    Order order = new Order(shop, product, l.quantity(), "VOICE");
                    order.setRawInput(req.transcript());
                    applyNeededBy(order, req.neededByDays());
                    return persistAndPool(order);
                })
                .toList();
    }

    // ---- Text intake ----

    @Transactional
    public OrderDto createFromText(Long userId, CreateOrderRequest req) {
        Shop shop = requireShop(userId);
        Product product = productRepository.findByNameIgnoreCase(req.productName())
                .orElseThrow(() -> ApiException.badRequest(
                        "Unknown product '" + req.productName() + "'. See GET /api/products for the catalog."));
        Order order = new Order(shop, product, req.quantity(), "TEXT");
        order.setRawInput(req.productName() + " x " + req.quantity());
        order.setNotes(req.notes());
        applyNeededBy(order, req.neededByDays());
        return persistAndPool(order);
    }

    private OrderDto persistAndPool(Order order) {
        Shop shop = order.getShop();
        if (!trustScoreService.canPool(shop)) {
            throw ApiException.forbidden(
                    "This shop is FLAGGED and cannot join pools until its trust score recovers.");
        }
        order.setStatus(OrderStatus.PENDING_POOL);
        order = orderRepository.save(order);
        // Match into a pool immediately (real-time pooling).
        poolingService.matchOrderIntoPool(order);
        return toDto(orderRepository.findById(order.getId()).orElseThrow());
    }

    private void applyNeededBy(Order order, Integer neededByDays) {
        int days = neededByDays != null ? neededByDays : 5;
        order.setNeededBy(Instant.now().plus(days, ChronoUnit.DAYS));
    }

    // ---- Editing / cancellation ----

    @Transactional
    public OrderDto updateQuantity(Long userId, Long orderId, double newQuantity) {
        Order order = requireOwnedOrder(userId, orderId);
        if (order.getStatus() != OrderStatus.PENDING_POOL && order.getStatus() != OrderStatus.DRAFT) {
            throw ApiException.badRequest("Order can only be edited before it is pooled");
        }
        if (newQuantity <= 0) throw ApiException.badRequest("Quantity must be positive");
        order.setQuantity(newQuantity);
        return toDto(orderRepository.save(order));
    }

    @Transactional
    public OrderDto cancel(Long userId, Long orderId) {
        Order order = requireOwnedOrder(userId, orderId);
        if (order.getStatus().ordinal() >= OrderStatus.CONFIRMED.ordinal()
                && order.getStatus() != OrderStatus.CANCELLED) {
            throw ApiException.badRequest("Order can no longer be cancelled after the deal is confirmed");
        }
        // If it was pooled but not yet confirmed, detach it from its (still-open) pool.
        if (order.getPool() != null) {
            poolingService.removeOrderFromPool(order);
        }
        order.setStatus(OrderStatus.CANCELLED);
        return toDto(orderRepository.save(order));
    }

    // ---- Listing ----

    @Transactional(readOnly = true)
    public List<OrderDto> listForShop(Long userId) {
        Shop shop = requireShop(userId);
        return orderRepository.findByShopIdOrderByCreatedAtDesc(shop.getId())
                .stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public OrderDto get(Long userId, Long orderId) {
        return toDto(requireOwnedOrder(userId, orderId));
    }

    // ---- Recurring templates ----

    @Transactional
    public TemplateDto createTemplate(Long userId, CreateTemplateRequest req) {
        Shop shop = requireShop(userId);
        Product product = productRepository.findByNameIgnoreCase(req.productName())
                .orElseThrow(() -> ApiException.badRequest("Unknown product '" + req.productName() + "'"));
        RecurringOrderTemplate t = new RecurringOrderTemplate(shop, product, req.label(), req.quantity());
        if (req.cadenceDays() != null) t.setCadenceDays(req.cadenceDays());
        return toTemplateDto(templateRepository.save(t));
    }

    @Transactional(readOnly = true)
    public List<TemplateDto> listTemplates(Long userId) {
        Shop shop = requireShop(userId);
        return templateRepository.findByShopId(shop.getId()).stream().map(this::toTemplateDto).toList();
    }

    @Transactional
    public OrderDto runTemplate(Long userId, Long templateId) {
        Shop shop = requireShop(userId);
        RecurringOrderTemplate t = templateRepository.findById(templateId)
                .orElseThrow(() -> ApiException.notFound("Template"));
        if (!t.getShop().getId().equals(shop.getId())) throw ApiException.forbidden("Not your template");
        Order order = new Order(shop, t.getProduct(), t.getQuantity(), "TEXT");
        order.setRawInput("Recurring: " + t.getLabel());
        applyNeededBy(order, t.getCadenceDays());
        return persistAndPool(order);
    }

    // ---- Helpers ----

    private Shop requireShop(Long userId) {
        return shopRepository.findByOwnerId(userId)
                .orElseThrow(() -> ApiException.forbidden("Only shop owners can place orders"));
    }

    private Order requireOwnedOrder(Long userId, Long orderId) {
        Shop shop = requireShop(userId);
        Order order = orderRepository.findById(orderId).orElseThrow(() -> ApiException.notFound("Order"));
        if (!order.getShop().getId().equals(shop.getId())) {
            throw ApiException.forbidden("This order does not belong to your shop");
        }
        return order;
    }

    public OrderDto toDto(Order o) {
        return new OrderDto(
                o.getId(), o.getShop().getId(), o.getShop().getName(),
                o.getProduct().getName(), o.getProduct().getCategory(), o.getProduct().getBaseUnit(),
                o.getQuantity(), o.getStatus().name(), o.getSource(), o.getRawInput(),
                o.getPool() != null ? o.getPool().getId() : null,
                o.getConfirmedUnitPrice(),
                o.getConfirmedUnitPrice() != null ? o.getConfirmedLineTotal() : null,
                o.getNeededBy(), o.getCreatedAt());
    }

    private TemplateDto toTemplateDto(RecurringOrderTemplate t) {
        return new TemplateDto(t.getId(), t.getLabel(), t.getProduct().getName(),
                t.getProduct().getBaseUnit(), t.getQuantity(), t.getCadenceDays());
    }
}

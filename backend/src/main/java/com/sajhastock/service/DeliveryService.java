package com.sajhastock.service;

import com.sajhastock.dto.CommonDtos.DeliveryDto;
import com.sajhastock.entity.*;
import com.sajhastock.enums.DeliveryStatus;
import com.sajhastock.enums.NotificationType;
import com.sajhastock.enums.OrderStatus;
import com.sajhastock.enums.PoolStatus;
import com.sajhastock.enums.Role;
import com.sajhastock.repository.*;
import com.sajhastock.util.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Consolidated delivery coordination: one delivery run per confirmed pool, assignable to a delivery
 * partner, with status tracking and proof-of-delivery capture. Completing a delivery marks member
 * orders fulfilled and rewards each shop's trust score.
 */
@Service
public class DeliveryService {

    private final DeliveryRepository deliveryRepository;
    private final PoolRepository poolRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final TrustScoreService trustScoreService;
    private final NotificationService notificationService;

    public DeliveryService(DeliveryRepository deliveryRepository, PoolRepository poolRepository,
                           OrderRepository orderRepository, UserRepository userRepository,
                           TrustScoreService trustScoreService, NotificationService notificationService) {
        this.deliveryRepository = deliveryRepository;
        this.poolRepository = poolRepository;
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.trustScoreService = trustScoreService;
        this.notificationService = notificationService;
    }

    @Transactional
    public DeliveryDto scheduleForPool(Long poolId) {
        Pool pool = poolRepository.findById(poolId).orElseThrow(() -> ApiException.notFound("Pool"));
        if (pool.getStatus()!=PoolStatus.CONFIRMED && pool.getStatus()!=PoolStatus.INVOICED) {
            throw ApiException.badRequest("Pool must be confirmed before scheduling delivery");
        }
        Delivery delivery = deliveryRepository.findByPoolId(poolId).orElseGet(Delivery::new);
        if(delivery.getId()!=null) return toDto(delivery);
        delivery.setPool(pool);
        if (delivery.getScheduledAt() == null) {
            delivery.setScheduledAt(Instant.now().plus(2, ChronoUnit.DAYS));
        }
        delivery.setStatus(DeliveryStatus.SCHEDULED);
        deliveryRepository.save(delivery);

        notifyMembers(pool, NotificationType.DELIVERY_ALERT,
                "Consolidated delivery scheduled for " + pool.getProduct().getName() + ".");
        return toDto(delivery);
    }

    @Transactional
    public DeliveryDto assignPartner(Long deliveryId, Long partnerUserId) {
        Delivery delivery = deliveryRepository.findById(deliveryId)
                .orElseThrow(() -> ApiException.notFound("Delivery"));
        User partner = userRepository.findById(partnerUserId)
                .orElseThrow(() -> ApiException.notFound("User"));
        if (partner.getRole() != Role.DELIVERY_PARTNER) {
            throw ApiException.badRequest("User is not a delivery partner");
        }
        if(delivery.getStatus()!=DeliveryStatus.SCHEDULED) throw ApiException.conflict("Already assigned");
        delivery.setDeliveryPartner(partner);
        delivery.setStatus(DeliveryStatus.ASSIGNED);
        deliveryRepository.save(delivery);
        notificationService.notify(partner, NotificationType.DELIVERY_ALERT,
                "You have been assigned a pooled delivery for "
                        + delivery.getPool().getProduct().getName(), "/deliveries");
        return toDto(delivery);
    }

    @Transactional
    public DeliveryDto updateStatus(User actor,Long deliveryId, String status, String proofRef, String notes) {
        Delivery delivery = deliveryRepository.findById(deliveryId)
                .orElseThrow(() -> ApiException.notFound("Delivery"));
        if(actor.getRole()!=Role.ADMIN && (delivery.getDeliveryPartner()==null ||
                !delivery.getDeliveryPartner().getId().equals(actor.getId())))
            throw ApiException.forbidden("Not assigned to this delivery");
        if(delivery.getStatus()==DeliveryStatus.DELIVERED) throw ApiException.conflict("Delivery complete");
        DeliveryStatus newStatus;
        try {
            newStatus = DeliveryStatus.valueOf(status);
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("Unknown delivery status: " + status);
        }
        if(newStatus!=DeliveryStatus.OUT_FOR_DELIVERY && newStatus!=DeliveryStatus.DELIVERED && newStatus!=DeliveryStatus.FAILED)
            throw ApiException.badRequest("Choose a delivery outcome");
        delivery.setStatus(newStatus);
        if(newStatus!=DeliveryStatus.OUT_FOR_DELIVERY) delivery.clearPosition();
        if (notes != null) delivery.setNotes(notes);

        if (newStatus == DeliveryStatus.OUT_FOR_DELIVERY) {
            setOrderStatuses(delivery.getPool(), OrderStatus.OUT_FOR_DELIVERY);
            notifyMembers(delivery.getPool(), NotificationType.DELIVERY_ALERT,
                    "Your pooled order is out for delivery.");
        } else if (newStatus == DeliveryStatus.DELIVERED) {
            delivery.setDeliveredAt(Instant.now());
            delivery.setProofRef(proofRef != null ? proofRef : "POD-" + delivery.getId());
            completeDelivery(delivery);
        }
        deliveryRepository.save(delivery);
        return toDto(delivery);
    }

    public List<java.util.Map<String,Object>> partners() {
        return userRepository.findByRole(Role.DELIVERY_PARTNER).stream().filter(User::isEnabled)
            .map(u->java.util.Map.<String,Object>of("id",u.getId(),"name",u.getFullName())).toList();
    }

    @Transactional
    public void position(User actor,Long id,Double latitude,Double longitude) {
        var run=deliveryRepository.findById(id).orElseThrow(()->ApiException.notFound("Delivery"));
        if(run.getDeliveryPartner()==null || !run.getDeliveryPartner().getId().equals(actor.getId()) ||
                run.getStatus()!=DeliveryStatus.OUT_FOR_DELIVERY)
            throw ApiException.forbidden("Only the active assigned partner may share a location");
        if(latitude==null && longitude==null){run.clearPosition();return;}
        if(latitude==null || longitude==null || !Double.isFinite(latitude) || !Double.isFinite(longitude) ||
                Math.abs(latitude)>90 || Math.abs(longitude)>180) throw ApiException.badRequest("Invalid coordinates");
        run.setSharedAt(Instant.now());
        run.setSharedLat(Math.round(latitude*1000)/1000.0);
        run.setSharedLng(Math.round(longitude*1000)/1000.0);
        notifyMembers(run.getPool(),NotificationType.DELIVERY_ALERT,"New delivery location · check your local map");
    }

    private void completeDelivery(Delivery delivery) {
        Pool pool = delivery.getPool();
        List<Order> orders = orderRepository.findByPoolId(pool.getId()).stream()
                .filter(o -> o.getStatus() != OrderStatus.CANCELLED)
                .toList();
        for (Order o : orders) {
            o.setStatus(OrderStatus.FULFILLED);
            orderRepository.save(o);
            trustScoreService.onFulfilled(o.getShop());
        }
        pool.setStatus(PoolStatus.COMPLETED);
        poolRepository.save(pool);
        notifyMembers(pool, NotificationType.DELIVERY_ALERT,
                "Delivered! Your pooled order for " + pool.getProduct().getName()
                        + " is complete. Trust score updated.");
    }

    private void setOrderStatuses(Pool pool, OrderStatus status) {
        orderRepository.findByPoolId(pool.getId()).stream()
                .filter(o -> o.getStatus() != OrderStatus.CANCELLED)
                .forEach(o -> {
                    o.setStatus(status);
                    orderRepository.save(o);
                });
    }

    private void notifyMembers(Pool pool, NotificationType type, String message) {
        orderRepository.findByPoolId(pool.getId()).stream()
                .filter(o -> o.getStatus() != OrderStatus.CANCELLED)
                .map(o -> o.getShop().getOwner())
                .distinct()
                .forEach(owner -> notificationService.notify(owner, type, message, "/studio?tab=map"));
    }

    @Transactional(readOnly = true)
    public DeliveryDto getForPool(Long poolId) {
        return toDto(deliveryRepository.findByPoolId(poolId)
                .orElseThrow(() -> ApiException.notFound("Delivery for pool " + poolId)));
    }

    @Transactional(readOnly = true)
    public List<DeliveryDto> listForPartner(Long userId) {
        return deliveryRepository.findByDeliveryPartnerId(userId).stream().map(this::toDto).toList();
    }

    private DeliveryDto toDto(Delivery d) {
        return new DeliveryDto(d.getId(), d.getPool().getId(), d.getPool().getProduct().getName(),
                d.getStatus().name(),
                d.getDeliveryPartner() != null ? d.getDeliveryPartner().getFullName() : null,
                d.getScheduledAt(), d.getDeliveredAt(), d.getProofRef(), d.getNotes());
    }
}

package com.ecommerce.modules.shipping.service;

import com.ecommerce.common.exception.BadRequestException;
import com.ecommerce.common.exception.ResourceNotFoundException;
import com.ecommerce.modules.order.entity.Order;
import com.ecommerce.modules.order.entity.OrderStatus;
import com.ecommerce.modules.order.repository.OrderRepository;
import com.ecommerce.modules.shipping.dto.*;
import com.ecommerce.modules.shipping.entity.Shipment;
import com.ecommerce.modules.shipping.entity.ShipmentStatus;
import com.ecommerce.modules.shipping.entity.ShipmentTracking;
import com.ecommerce.modules.shipping.repository.ShipmentRepository;
import com.ecommerce.modules.shipping.repository.ShipmentTrackingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ShippingService {

    private final ShipmentRepository shipmentRepository;
    private final ShipmentTrackingRepository trackingRepository;
    private final OrderRepository orderRepository;

    @Transactional
    public ShipmentDto createShipment(Long orderId, CreateShipmentRequest request) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", orderId));

        if (order.getStatus() != OrderStatus.CONFIRMED && order.getStatus() != OrderStatus.PROCESSING) {
            throw new BadRequestException("Shipment can only be created for confirmed or processing orders");
        }

        Shipment shipment = Shipment.builder()
                .order(order)
                .carrier(request.getCarrier().trim())
                .trackingNumber(request.getTrackingNumber().trim())
                .trackingUrl(request.getTrackingUrl() != null && !request.getTrackingUrl().isBlank() ? request.getTrackingUrl().trim() : null)
                .status(ShipmentStatus.CREATED)
                .shippingMethod(request.getShippingMethod())
                .estimatedDelivery(request.getEstimatedDelivery())
                .build();
        Shipment savedShipment = shipmentRepository.save(shipment);

        order.setStatus(OrderStatus.PROCESSING);
        orderRepository.save(order);

        ShipmentTracking event = ShipmentTracking.builder()
                .shipment(savedShipment)
                .status("CREATED")
                .statusDescription("Shipment created with carrier " + request.getCarrier())
                .build();
        trackingRepository.save(event);

        return mapToDto(savedShipment);
    }

    @Transactional
    public ShipmentDto upsertOrderTracking(String idOrOrderNumber, UpdateOrderTrackingRequest request) {
        Order order;
        try {
            Long numericId = Long.parseLong(idOrOrderNumber);
            order = orderRepository.findById(numericId)
                    .orElseGet(() -> orderRepository.findByOrderNumber(idOrOrderNumber)
                            .orElseThrow(() -> new ResourceNotFoundException("Order", "id or orderNumber", idOrOrderNumber)));
        } catch (NumberFormatException e) {
            order = orderRepository.findByOrderNumber(idOrOrderNumber)
                    .orElseThrow(() -> new ResourceNotFoundException("Order", "orderNumber", idOrOrderNumber));
        }

        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new BadRequestException("Cannot add delivery tracking to a cancelled order");
        }

        String rawTrackNum = request.getTrackingNumber() != null ? request.getTrackingNumber().trim() : "";
        String rawTrackUrl = request.getTrackingUrl() != null ? request.getTrackingUrl().trim() : "";
        if (rawTrackNum.isBlank() && rawTrackUrl.isBlank()) {
            throw new BadRequestException("Please enter a Tracking ID or Tracking URL");
        }

        String carrier = (request.getCarrier() != null && !request.getCarrier().isBlank())
                ? request.getCarrier().trim()
                : "Courier";
        String finalTrackingNumber = !rawTrackNum.isBlank() ? rawTrackNum : ("TRK-" + order.getOrderNumber());

        Shipment shipment = shipmentRepository.findByOrderId(order.getId()).orElse(null);
        boolean isNew = (shipment == null);
        if (isNew) {
            shipment = Shipment.builder()
                    .order(order)
                    .carrier(carrier)
                    .trackingNumber(finalTrackingNumber)
                    .trackingUrl(!rawTrackUrl.isBlank() ? rawTrackUrl : null)
                    .status(ShipmentStatus.IN_TRANSIT)
                    .shippingMethod("STANDARD")
                    .shippedAt(Instant.now())
                    .build();
        } else {
            shipment.setCarrier(carrier);
            shipment.setTrackingNumber(finalTrackingNumber);
            shipment.setTrackingUrl(!rawTrackUrl.isBlank() ? rawTrackUrl : null);
            shipment.setUpdatedAt(Instant.now());
            if (shipment.getShippedAt() == null) {
                shipment.setShippedAt(Instant.now());
            }
        }

        if (request.getStatus() != null) {
            order.setStatus(request.getStatus());
            if (request.getStatus() == OrderStatus.DELIVERED) {
                shipment.setStatus(ShipmentStatus.DELIVERED);
                shipment.setDeliveredAt(Instant.now());
            } else if (request.getStatus() == OrderStatus.OUT_FOR_DELIVERY) {
                shipment.setStatus(ShipmentStatus.OUT_FOR_DELIVERY);
            } else if (request.getStatus() == OrderStatus.SHIPPED) {
                shipment.setStatus(ShipmentStatus.IN_TRANSIT);
            }
        } else if (order.getStatus() == OrderStatus.CONFIRMED
                || order.getStatus() == OrderStatus.PENDING
                || order.getStatus() == OrderStatus.PAYMENT_PENDING
                || order.getStatus() == OrderStatus.PROCESSING) {
            order.setStatus(OrderStatus.SHIPPED);
            shipment.setStatus(ShipmentStatus.IN_TRANSIT);
        }

        Shipment savedShipment = shipmentRepository.save(shipment);
        order.setShipment(savedShipment);
        orderRepository.save(order);

        String eventNote = (request.getNotes() != null && !request.getNotes().isBlank())
                ? request.getNotes().trim()
                : "Delivery tracking assigned (" + carrier + ": " + finalTrackingNumber + ")";
        ShipmentTracking event = ShipmentTracking.builder()
                .shipment(savedShipment)
                .status(isNew ? "DISPATCHED" : "TRACKING_UPDATED")
                .statusDescription(eventNote)
                .build();
        trackingRepository.save(event);

        log.info("Admin set tracking for order {}: carrier={}, trackingNumber={}, trackingUrl={}",
                order.getOrderNumber(), carrier, finalTrackingNumber, rawTrackUrl);

        return mapToDto(savedShipment);
    }

    @Transactional
    public ShipmentDto updateShipmentStatus(Long shipmentId, UpdateShipmentStatusRequest request) {
        Shipment shipment = shipmentRepository.findById(shipmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Shipment", "id", shipmentId));

        shipment.setStatus(request.getStatus());

        if (request.getStatus() == ShipmentStatus.IN_TRANSIT && shipment.getShippedAt() == null) {
            shipment.setShippedAt(Instant.now());
            shipment.getOrder().setStatus(OrderStatus.SHIPPED);
        } else if (request.getStatus() == ShipmentStatus.OUT_FOR_DELIVERY) {
            shipment.getOrder().setStatus(OrderStatus.OUT_FOR_DELIVERY);
        } else if (request.getStatus() == ShipmentStatus.DELIVERED) {
            shipment.setDeliveredAt(Instant.now());
            shipment.getOrder().setStatus(OrderStatus.DELIVERED);
        }
        orderRepository.save(shipment.getOrder());

        Shipment savedShipment = shipmentRepository.save(shipment);

        ShipmentTracking event = ShipmentTracking.builder()
                .shipment(savedShipment)
                .status(request.getStatus().name())
                .location(request.getLocation())
                .statusDescription(request.getStatusDescription())
                .build();
        trackingRepository.save(event);

        return mapToDto(savedShipment);
    }

    @Transactional(readOnly = true)
    public ShipmentDto getShipmentByOrderNumber(String orderNumber) {
        Order order = orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "orderNumber", orderNumber));

        Shipment shipment = shipmentRepository.findByOrderId(order.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Shipment for order", "orderNumber", orderNumber));

        return mapToDto(shipment);
    }

    @Transactional(readOnly = true)
    public ShipmentDto getShipmentByTrackingNumber(String trackingNumber) {
        Shipment shipment = shipmentRepository.findByTrackingNumber(trackingNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Shipment", "trackingNumber", trackingNumber));

        return mapToDto(shipment);
    }

    private ShipmentDto mapToDto(Shipment s) {
        List<ShipmentTrackingDto> history = trackingRepository.findByShipmentIdOrderByRecordedAtDesc(s.getId())
                .stream()
                .map(t -> ShipmentTrackingDto.builder()
                        .id(t.getId())
                        .status(t.getStatus())
                        .location(t.getLocation())
                        .statusDescription(t.getStatusDescription())
                        .recordedAt(t.getRecordedAt())
                        .build())
                .collect(Collectors.toList());

        return ShipmentDto.builder()
                .id(s.getId())
                .orderId(s.getOrder().getId())
                .orderNumber(s.getOrder().getOrderNumber())
                .carrier(s.getCarrier())
                .trackingNumber(s.getTrackingNumber())
                .trackingUrl(s.getTrackingUrl())
                .status(s.getStatus())
                .shippingMethod(s.getShippingMethod())
                .shippedAt(s.getShippedAt())
                .estimatedDelivery(s.getEstimatedDelivery())
                .deliveredAt(s.getDeliveredAt())
                .trackingHistory(history)
                .build();
    }
}


package com.meal.order.service;

import com.meal.contract.common.ApiResponse;
import com.meal.contract.common.PageResponse;
import com.meal.contract.constant.OrderStatus;
import com.meal.contract.constant.PaymentMethod;
import com.meal.contract.constant.PaymentStatus;
import com.meal.contract.dto.*;
import com.meal.contract.event.OrderCreatedEvent;
import com.meal.contract.event.OrderStatusChangedEvent;
import com.meal.contract.event.PaymentPaidEvent;
import com.meal.order.dto.request.BuyNowRequest;
import com.meal.order.dto.request.CreateOrderRequest;
import com.meal.order.dto.response.DashboardResponse;
import com.meal.order.dto.response.OrderItemResponse;
import com.meal.order.dto.response.OrderResponse;
import com.meal.order.entity.Order;
import com.meal.order.entity.OrderItem;
import com.meal.order.exception.AppException;
import com.meal.order.exception.ErrorCode;
import com.meal.order.repository.OrderRepository;
import com.meal.order.repository.httpclient.CartClient;
import com.meal.order.repository.httpclient.PaymentClient;
import com.meal.order.repository.httpclient.ProductClient;
import com.meal.order.repository.httpclient.ProfileClient;
import feign.FeignException;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class OrderService {

    OrderRepository orderRepository;
    CartClient cartClient;
    ProfileClient profileClient;
    PaymentClient paymentClient;
    ProductClient productClient;
    OrderNotificationPublisher notificationPublisher;
    ApplicationEventPublisher eventPublisher;

    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request) {
        String userId = SecurityContextHolder.getContext().getAuthentication().getName();
        CartResponse cart = cartClient.getMyCart().getResults();

        if (Objects.isNull(cart) || Objects.isNull(cart.items()) || cart.items().isEmpty()) {
            throw new AppException(ErrorCode.CART_EMPTY);
        }

        Order order = Order.builder()
                .orderCode(generateOrderCode())
                .userId(userId)
                .receiverName(request.receiverName().trim())
                .phone(request.phone().trim())
                .address(request.address().trim())
                .note(StringUtils.hasText(request.note())
                        ? request.note().trim()
                        : null
                )
                .status(OrderStatus.PENDING)
                .paymentMethod(request.paymentMethod())
                .paymentStatus(PaymentStatus.UNPAID)
                .totalAmount(BigDecimal.ZERO)
                .build();

        BigDecimal totalAmount = BigDecimal.ZERO;

        for (CartItemResponse cartItem : cart.items()) {
            if (cartItem.quantity() <= 0) {
                throw new AppException(ErrorCode.INVALID_QUANTITY);
            }

            BigDecimal itemTotal = cartItem.price().multiply(BigDecimal.valueOf(cartItem.quantity()));

            OrderItem orderItem = OrderItem.builder()
                    .order(order)
                    .productId(cartItem.productId())
                    .productName(cartItem.productName())
                    .image(cartItem.image())
                    .size(StringUtils.hasText(cartItem.size()) ? cartItem.size().trim() : null)
                    .unitPrice(cartItem.price())
                    .quantity(cartItem.quantity())
                    .build();

            order.getItems().add(orderItem);
            totalAmount = totalAmount.add(itemTotal);
        }

        order.setTotalAmount(totalAmount);

        Order savedOrder = orderRepository.save(order);

        PaymentResponse payment = null;

        if (request.paymentMethod() == PaymentMethod.PAYOS) {
            payment = createPayOSPayment(savedOrder);
        }

        clearCartQuietly();
        notifyQuietly(savedOrder);

        eventPublisher.publishEvent(
                new OrderCreatedEvent(savedOrder.getId(), savedOrder.getOrderCode()));

        return toResponse(savedOrder, payment);
    }

    @Transactional
    public OrderResponse buyNow(BuyNowRequest request) {
        if (Objects.isNull(request)) {
            throw new AppException(ErrorCode.INVALID_REQUEST);
        }

        if (!StringUtils.hasText(request.receiverName())
                || !StringUtils.hasText(request.phone())
                || !StringUtils.hasText(request.address())) {
            throw new AppException(ErrorCode.INVALID_REQUEST);
        }

        PaymentMethod paymentMethod = request.paymentMethod();

        if (Objects.isNull(paymentMethod)
                || (paymentMethod != PaymentMethod.COD
                && paymentMethod != PaymentMethod.PAYOS)) {
            throw new AppException(ErrorCode.INVALID_PAYMENT_METHOD);
        }

        FoodOrderRequest foodRequest = request.foodRequest();

        if (Objects.isNull(foodRequest)
                || !StringUtils.hasText(foodRequest.productId())
                || Objects.isNull(foodRequest.quantity())
                || foodRequest.quantity() <= 0
                || foodRequest.quantity() > 100
                || !StringUtils.hasText(foodRequest.size())) {
            throw new AppException(ErrorCode.INVALID_REQUEST);
        }

        String userId = SecurityContextHolder.getContext()
                .getAuthentication()
                .getName();

        var productResponse = productClient.getProduct(foodRequest.productId());

        if (Objects.isNull(productResponse)
                || Objects.isNull(productResponse.getResults())) {
            throw new AppException(ErrorCode.PRODUCT_NOT_FOUND);
        }

        var food = productResponse.getResults();

        if (Objects.isNull(food.size())
                || Objects.isNull(food.price())
                || food.size().isEmpty()
                || food.size().size() != food.price().size()) {
            throw new AppException(ErrorCode.INVALID_SIZE);
        }

        String selectedSize = foodRequest.size().trim();
        int sizeIndex = food.size().indexOf(selectedSize);

        if (sizeIndex < 0) {
            throw new AppException(ErrorCode.INVALID_SIZE);
        }

        BigDecimal unitPrice = food.price().get(sizeIndex);

        if (Objects.isNull(unitPrice) || unitPrice.signum() <= 0) {
            throw new AppException(ErrorCode.INVALID_PRODUCT_PRICE);
        }

        BigDecimal totalAmount = unitPrice.multiply(
                BigDecimal.valueOf(foodRequest.quantity())
        );

        Order order = Order.builder()
                .orderCode(generateOrderCode())
                .userId(userId)
                .receiverName(request.receiverName().trim())
                .phone(request.phone().trim())
                .address(request.address().trim())
                .note(StringUtils.hasText(request.note())
                        ? request.note().trim()
                        : null)
                .status(OrderStatus.PENDING)
                .paymentMethod(paymentMethod)
                .paymentStatus(PaymentStatus.UNPAID)
                .totalAmount(totalAmount)
                .build();

        OrderItem orderItem = OrderItem.builder()
                .order(order)
                .productId(food.id())
                .productName(food.name())
                .image(food.image())
                .size(selectedSize)
                .unitPrice(unitPrice)
                .quantity(foodRequest.quantity())
                .build();

        order.getItems().add(orderItem);

        Order savedOrder = orderRepository.save(order);

        PaymentResponse payment = null;

        if (paymentMethod == PaymentMethod.PAYOS) {
            payment = createPayOSPayment(savedOrder);
        }

        notifyQuietly(savedOrder);

        eventPublisher.publishEvent(
                new OrderCreatedEvent(savedOrder.getId(), savedOrder.getOrderCode())
        );

        return toResponse(savedOrder, payment);
    }

    private PaymentResponse createPayOSPayment(Order order) {
        try {
            CreatePaymentRequest request = CreatePaymentRequest.builder()
                    .orderId(order.getId())
                    .amount(order.getTotalAmount())
                    .build();

            ApiResponse<PaymentResponse> response = paymentClient.createPayment(request);

            if (Objects.isNull(response) || Objects.isNull(response.getResults())) {
                throw new AppException(ErrorCode.PAYMENT_SERVICE_ERROR);
            }

            return response.getResults();
        } catch (FeignException e) {
            log.error("Payment service error. orderId={}, status={}", order.getId(), e.status(), e);
            throw new AppException(ErrorCode.PAYMENT_SERVICE_ERROR);
        }
    }

    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> getMyOrders(int page, int size) {
        String userId = SecurityContextHolder.getContext().getAuthentication().getName();

        Sort sort = Sort.by(Sort.Direction.DESC, "createdAt").descending();
        Pageable pageable = PageRequest.of(page - 1, size, sort);
        var data = orderRepository.findByUserId(userId, pageable);
        if (Objects.isNull(data)) {
            throw new AppException(ErrorCode.ORDER_IS_EMPTY);
        }

        return toPage(data, page);
    }

    @Transactional(readOnly = true)
    public OrderResponse getMyOrder(String id) {
        return toResponse(findOwnedOrder(id));
    }

    @Transactional
    public OrderResponse cancelMyOrder(String id) {
        Order order = findOwnedOrder(id);

        if (!OrderStatus.PENDING.equals(order.getStatus())
                || PaymentStatus.PAID.equals(order.getPaymentStatus())) {
            throw new AppException(ErrorCode.ORDER_CANNOT_CANCEL);
        }

        order.setStatus(OrderStatus.CANCELLED);
        publishStatusChanged(order);
        return toResponse(order);
    }

    /** Số liệu "hôm nay" tính theo giờ Việt Nam, dựa trên thời điểm tạo đơn. */
    @Transactional(readOnly = true)
    public DashboardResponse getDashboard() {
        var zone = java.time.ZoneId.of("Asia/Ho_Chi_Minh");
        var start = java.time.LocalDate.now(zone).atStartOfDay(zone).toInstant();
        var today = orderRepository.findByCreatedAtGreaterThanEqualOrderByCreatedAtDesc(start);
        var paid = today.stream()
                .filter(o -> o.getPaymentStatus() == PaymentStatus.PAID && o.getStatus() != OrderStatus.CANCELLED)
                .toList();

        var byHour = today.stream().collect(java.util.stream.Collectors.groupingBy(
                o -> o.getCreatedAt().atZone(zone).getHour()));
        int first = byHour.keySet().stream().mapToInt(Integer::intValue).min().orElse(7);
        int last = byHour.keySet().stream().mapToInt(Integer::intValue).max().orElse(21);
        var hours = java.util.stream.IntStream.rangeClosed(Math.min(7, first), Math.max(21, last))
                .mapToObj(h -> {
                    var list = byHour.getOrDefault(h, java.util.List.of());
                    var revenue = list.stream()
                            .filter(paid::contains)
                            .map(o -> o.getTotalAmount())
                            .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
                    return new com.meal.order.dto.response.DashboardResponse.Hour(h, list.size(), revenue);
                })
                .toList();

        var topItems = today.stream()
                .filter(o -> o.getStatus() != OrderStatus.CANCELLED)
                .flatMap(o -> o.getItems().stream())
                .collect(java.util.stream.Collectors.groupingBy(i -> i.getProductId()))
                .values().stream()
                .map(items -> new com.meal.order.dto.response.DashboardResponse.TopItem(
                        items.getFirst().getProductId(),
                        items.getFirst().getProductName(),
                        items.stream().mapToLong(i -> i.getQuantity()).sum()))
                .sorted((a, b) -> Long.compare(b.quantity(), a.quantity()))
                .limit(5)
                .toList();

        return new com.meal.order.dto.response.DashboardResponse(
                paid.stream().map(o -> o.getTotalAmount()).reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add),
                paid.size(),
                today.size(),
                orderRepository.countByStatus(OrderStatus.PENDING),
                orderRepository.countByStatus(OrderStatus.COMPLETED),
                hours,
                topItems,
                today.stream().limit(5).map(this::toResponse).toList());
    }

    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> getAllOrders(OrderStatus status, int page, int size) {

        Sort sort = Sort.by(Sort.Direction.DESC, "createdAt").descending();
        Pageable pageable = PageRequest.of(page - 1, size, sort);

        var response = Objects.isNull(status)
                ? orderRepository.findAll(pageable)
                : orderRepository.findByStatus(status, pageable);

        return toPage(response, page);
    }

    @Transactional
    public OrderResponse updateStatus(String id, OrderStatus next) {
        Order order = orderRepository.findById(id).orElseThrow(
                () -> new AppException(ErrorCode.ORDER_NOT_FOUND));

        if (!order.getStatus().canTransitionTo(next)) {
            throw new AppException(ErrorCode.INVALID_ORDER_STATUS);
        }

        order.setStatus(next);

        if (Objects.equals(next, OrderStatus.COMPLETED)
                && Objects.equals(order.getPaymentMethod(), PaymentMethod.COD)) {
            order.setPaymentStatus(PaymentStatus.PAID);
        }

        publishStatusChanged(order);
        return toResponse(order);
    }

    @Transactional
    public OrderResponse confirmPayment(String id) {
        Order order = orderRepository.findById(id).orElseThrow(
                () -> new AppException(ErrorCode.ORDER_NOT_FOUND));

        if (!Objects.equals(order.getPaymentMethod(), PaymentMethod.PAYOS)
                || Objects.equals(order.getPaymentStatus(), PaymentStatus.PAID)
                || Objects.equals(order.getStatus(), OrderStatus.CANCELLED)) {
            throw new AppException(ErrorCode.INVALID_PAYMENT_OPERATION);
        }

        order.setPaymentStatus(PaymentStatus.PAID);

        if (order.getStatus() == OrderStatus.PENDING) {
            order.setStatus(OrderStatus.CONFIRMED);
        }

        publishStatusChanged(order);
        return toResponse(order);
    }

    @Transactional
    public void applyPayment(PaymentPaidEvent event) {
        Order order = orderRepository.findById(event.orderId()).orElseThrow(
                () -> new AppException(ErrorCode.ORDER_NOT_FOUND));

        if (order.getPaymentStatus() == PaymentStatus.PAID) return;

        if (order.getTotalAmount().compareTo(event.amount()) != 0) {
            log.error("Amount mismatch, orderId={}", order.getId());
            return;
        }

        order.setPaymentStatus(PaymentStatus.PAID);

        if (order.getStatus() == OrderStatus.CANCELLED) {
            log.warn("Cần hoàn tiền, orderId={}", order.getId());
            return;
        }
        if (order.getStatus() == OrderStatus.PENDING) {
            order.setStatus(OrderStatus.CONFIRMED);
        }
        publishStatusChanged(order);
    }

    private void clearCartQuietly() {
        try {
            cartClient.clearMyCart();
        } catch (Exception e) {
            log.warn("Could not clear cart: {}", e.getMessage());
        }
    }

    private void notifyQuietly(Order order) {
        try {
            ApiResponse<ProfileResponse> response = profileClient.getMyProfile();
            ProfileResponse profile = Objects.isNull(response) ? null : response.getResults();

            if (!Objects.isNull(profile) && StringUtils.hasText(profile.email())) {
                notificationPublisher.publishOrderCreated(order, profile.email());
            }
        } catch (Exception e) {
            log.warn("Could not send order notification: {}", e.getMessage());
        }
    }

    private Order findOwnedOrder(String id) {
        String userId = SecurityContextHolder.getContext().getAuthentication().getName();
        return orderRepository.findByIdAndUserId(id, userId).orElseThrow(
                () -> new AppException(ErrorCode.ORDER_NOT_FOUND));
    }

    private void publishStatusChanged(Order order) {
        eventPublisher.publishEvent(new OrderStatusChangedEvent(
                order.getId(), order.getOrderCode(), order.getUserId(), order.getStatus()));
    }

    private String generateOrderCode() {
        return "MEAL" + UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 8)
                .toUpperCase();
    }

    private PageResponse<OrderResponse> toPage(Page<Order> data, int page) {
        return PageResponse.<OrderResponse>builder()
                .currentPage(Math.max(page, 1))
                .pageSize(data.getSize())
                .totalPage(data.getTotalPages())
                .totalElements(data.getTotalElements())
                .data(data.getContent().stream().map(this::toResponse).toList())
                .build();
    }

    private OrderResponse toResponse(Order order) {
        return toResponse(order, null);
    }

    private OrderResponse toResponse(Order order, PaymentResponse payment) {
        List<OrderItemResponse> items = order.getItems()
                .stream()
                .map(item -> new OrderItemResponse(
                        item.getId(),
                        item.getProductId(),
                        item.getProductName(),
                        item.getImage(),
                        item.getSize(),
                        item.getUnitPrice(),
                        item.getQuantity(),
                        item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity()))
                ))
                .toList();

        String checkoutUrl = !Objects.isNull(payment)
                ? payment.checkoutUrl()
                : null;

        return new OrderResponse(
                order.getId(),
                order.getOrderCode(),
                order.getUserId(),
                order.getReceiverName(),
                order.getPhone(),
                order.getAddress(),
                order.getNote(),
                order.getStatus(),
                order.getPaymentMethod(),
                order.getPaymentStatus(),
                order.getTotalAmount(),
                order.getCreatedAt(),
                items,
                checkoutUrl
        );
    }
}
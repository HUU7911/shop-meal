package com.meal.order.service;

import com.meal.contract.common.ApiResponse;
import com.meal.contract.common.PageResponse;
import com.meal.contract.constant.OrderStatus;
import com.meal.contract.constant.PaymentMethod;
import com.meal.contract.constant.PaymentStatus;
import com.meal.contract.dto.*;
import com.meal.contract.event.OrderCreatedEvent;
import com.meal.contract.event.OrderStatusChangedEvent;
import com.meal.order.dto.request.BuyNowRequest;
import com.meal.order.dto.request.CreateOrderRequest;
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
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    private static final String USER_ID = "user-1";

    @Mock OrderRepository orderRepository;
    @Mock CartClient cartClient;
    @Mock ProfileClient profileClient;
    @Mock PaymentClient paymentClient;
    @Mock ProductClient productClient;
    @Mock OrderNotificationPublisher notificationPublisher;
    @Mock ApplicationEventPublisher eventPublisher;

    @InjectMocks OrderService orderService;

    @BeforeEach
    void setUpSecurityContext() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(USER_ID, null, List.of()));
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    // =====================================================================
    // HELPERS - nếu constructor của DTO khác, chỉ cần sửa ở đây
    // =====================================================================

    /** CartItemResponse(id, productId, productName, price, image, quantity, size) */
    private CartItemResponse cartItem(String productId, String size, String price, int qty) {
        return new CartItemResponse("ci-" + productId, productId, "Pho bo",
                new BigDecimal(price), "img.png", qty, size);
    }

    /** CartResponse(id, userId, Set<CartItemResponse> items, totalPrice) - dùng LinkedHashSet để giữ thứ tự */
    @SuppressWarnings("unchecked")
    private void mockCart(List<CartItemResponse> items) {
        CartResponse cart = new CartResponse("cart-1", USER_ID,
                new java.util.LinkedHashSet<>(items), BigDecimal.ZERO);
        ApiResponse<CartResponse> res = mock(ApiResponse.class);
        when(res.getResults()).thenReturn(cart);
        when(cartClient.getMyCart()).thenReturn(res);
    }

    /** CreateOrderRequest(receiverName, phone, address, note, paymentMethod) */
    private CreateOrderRequest createReq(PaymentMethod method, String note) {
        return new CreateOrderRequest("  Nguyen Van A ", " 0900000000 ", " 1 Hang Bai ", note, method);
    }

    /** FoodOrderRequest(productId, size, quantity) */
    private FoodOrderRequest foodReq(String productId, String size, Integer qty) {
        return new FoodOrderRequest(productId, size, qty);
    }

    /** BuyNowRequest(receiverName, phone, address, note, paymentMethod, foodRequest) */
    private BuyNowRequest buyNowReq(PaymentMethod method, FoodOrderRequest food) {
        return new BuyNowRequest("Nguyen Van A", "0900000000", "1 Hang Bai", null, method, food);
    }

    /** FoodResponse(id, name, image, size, price) - đổi tên class/thứ tự field cho khớp project */
    @SuppressWarnings("unchecked")
    private void mockProduct(List<String> sizes, List<BigDecimal> prices) {
        FoodSnapshotResponse food = new FoodSnapshotResponse("p1", "Pho bo", "img.png", sizes, prices);
        ApiResponse<FoodSnapshotResponse> res = mock(ApiResponse.class);
        when(res.getResults()).thenReturn(food);
        when(productClient.getProduct("p1")).thenReturn(res);
    }

    @SuppressWarnings("unchecked")
    private void mockPayment(String checkoutUrl) {
        PaymentResponse payment = mock(PaymentResponse.class);
        when(payment.checkoutUrl()).thenReturn(checkoutUrl);
        ApiResponse<PaymentResponse> res = mock(ApiResponse.class);
        when(res.getResults()).thenReturn(payment);
        when(paymentClient.createPayment(any(CreatePaymentRequest.class))).thenReturn(res);
    }

    private void mockSaveReturnsArg() {
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private Order order(OrderStatus status, PaymentMethod method, PaymentStatus payStatus) {
        Order o = Order.builder()
                .id("o1")
                .orderCode("MEAL12345678")
                .userId(USER_ID)
                .receiverName("A")
                .phone("0900000000")
                .address("addr")
                .status(status)
                .paymentMethod(method)
                .paymentStatus(payStatus)
                .totalAmount(BigDecimal.TEN)
                .build();
        if (o.getItems() == null) {
            o.setItems(new ArrayList<>());
        }
        return o;
    }

    private void assertAppException(Runnable action, ErrorCode expected) {
        assertThatThrownBy(action::run)
                .isInstanceOf(AppException.class)
                .extracting("errorCode")
                .isEqualTo(expected);
    }

    // =====================================================================
    // createOrder
    // =====================================================================

    @Test
    @DisplayName("createOrder: giỏ hàng rỗng -> CART_EMPTY")
    @SuppressWarnings("unchecked")
    void createOrder_emptyCart() {
        mockCart(List.of());

        assertAppException(() -> orderService.createOrder(createReq(PaymentMethod.COD, null)),
                ErrorCode.CART_EMPTY);

        verify(orderRepository, never()).save(any());
    }

    @Test
    @DisplayName("createOrder: cart null -> CART_EMPTY")
    @SuppressWarnings("unchecked")
    void createOrder_nullCart() {
        ApiResponse<CartResponse> res = mock(ApiResponse.class);
        when(res.getResults()).thenReturn(null);
        when(cartClient.getMyCart()).thenReturn(res);

        assertAppException(() -> orderService.createOrder(createReq(PaymentMethod.COD, null)),
                ErrorCode.CART_EMPTY);
    }

    @Test
    @DisplayName("createOrder: quantity <= 0 -> INVALID_QUANTITY")
    void createOrder_invalidQuantity() {
        mockCart(List.of(cartItem("p1", "M", "50000", 0)));

        assertAppException(() -> orderService.createOrder(createReq(PaymentMethod.COD, null)),
                ErrorCode.INVALID_QUANTITY);

        verify(orderRepository, never()).save(any());
    }

    @Test
    @DisplayName("createOrder: COD thành công, tính tổng tiền, trim dữ liệu, clear cart, gửi event")
    void createOrder_cod_success() {
        mockCart(List.of(
                cartItem("p1", " M ", "50000", 2),
                cartItem("p2", "", "30000", 1)));
        mockSaveReturnsArg();
        when(profileClient.getMyProfile()).thenReturn(profileResponse("a@x.com"));

        OrderResponse result = orderService.createOrder(createReq(PaymentMethod.COD, "   "));

        ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).save(captor.capture());
        Order saved = captor.getValue();

        assertThat(saved.getUserId()).isEqualTo(USER_ID);
        assertThat(saved.getReceiverName()).isEqualTo("Nguyen Van A");
        assertThat(saved.getPhone()).isEqualTo("0900000000");
        assertThat(saved.getAddress()).isEqualTo("1 Hang Bai");
        assertThat(saved.getNote()).isNull();
        assertThat(saved.getStatus()).isEqualTo(OrderStatus.PENDING);
        assertThat(saved.getPaymentStatus()).isEqualTo(PaymentStatus.UNPAID);
        assertThat(saved.getTotalAmount()).isEqualByComparingTo("130000");
        assertThat(saved.getOrderCode()).matches("MEAL[A-Z0-9]{8}");
        assertThat(saved.getItems()).hasSize(2);
        assertThat(saved.getItems().get(0).getSize()).isEqualTo("M");
        assertThat(saved.getItems().get(1).getSize()).isNull();

        assertThat(result).isNotNull();
        verify(paymentClient, never()).createPayment(any());
        verify(cartClient).clearMyCart();
        verify(notificationPublisher).publishOrderCreated(any(Order.class), eq("a@x.com"));
        verify(eventPublisher).publishEvent(any(OrderCreatedEvent.class));
    }

    @Test
    @DisplayName("createOrder: PAYOS tạo payment và trả checkoutUrl")
    void createOrder_payos_success() {
        mockCart(List.of(cartItem("p1", "M", "50000", 1)));
        mockSaveReturnsArg();
        mockPayment("https://pay.os/checkout");
        when(profileClient.getMyProfile()).thenReturn(profileResponse("a@x.com"));

        OrderResponse result = orderService.createOrder(createReq(PaymentMethod.PAYOS, "ghi chu"));

        assertThat(result.checkoutUrl()).isEqualTo("https://pay.os/checkout");

        ArgumentCaptor<CreatePaymentRequest> captor = ArgumentCaptor.forClass(CreatePaymentRequest.class);
        verify(paymentClient).createPayment(captor.capture());
        assertThat(captor.getValue().amount()).isEqualByComparingTo("50000");
    }

    @Test
    @DisplayName("createOrder: PAYOS trả null -> PAYMENT_SERVICE_ERROR")
    @SuppressWarnings("unchecked")
    void createOrder_payos_nullResponse() {
        mockCart(List.of(cartItem("p1", "M", "50000", 1)));
        mockSaveReturnsArg();
        ApiResponse<PaymentResponse> res = mock(ApiResponse.class);
        when(res.getResults()).thenReturn(null);
        when(paymentClient.createPayment(any())).thenReturn(res);

        assertAppException(() -> orderService.createOrder(createReq(PaymentMethod.PAYOS, null)),
                ErrorCode.PAYMENT_SERVICE_ERROR);

        verify(cartClient, never()).clearMyCart();
    }

    @Test
    @DisplayName("createOrder: PAYOS ném FeignException -> PAYMENT_SERVICE_ERROR")
    void createOrder_payos_feignException() {
        mockCart(List.of(cartItem("p1", "M", "50000", 1)));
        mockSaveReturnsArg();
        FeignException ex = mock(FeignException.class);
        when(ex.status()).thenReturn(500);
        when(paymentClient.createPayment(any())).thenThrow(ex);

        assertAppException(() -> orderService.createOrder(createReq(PaymentMethod.PAYOS, null)),
                ErrorCode.PAYMENT_SERVICE_ERROR);
    }

    @Test
    @DisplayName("createOrder: lỗi clear cart / notification không làm fail đơn hàng")
    void createOrder_sideEffectFailures_areSwallowed() {
        mockCart(List.of(cartItem("p1", "M", "50000", 1)));
        mockSaveReturnsArg();
        doThrow(new RuntimeException("cart down")).when(cartClient).clearMyCart();
        when(profileClient.getMyProfile()).thenThrow(new RuntimeException("profile down"));

        OrderResponse result = orderService.createOrder(createReq(PaymentMethod.COD, null));

        assertThat(result).isNotNull();
        verify(notificationPublisher, never()).publishOrderCreated(any(), any());
        verify(eventPublisher).publishEvent(any(OrderCreatedEvent.class));
    }

    @Test
    @DisplayName("createOrder: profile không có email -> không gửi notification")
    void createOrder_noEmail_noNotification() {
        mockCart(List.of(cartItem("p1", "M", "50000", 1)));
        mockSaveReturnsArg();
        when(profileClient.getMyProfile()).thenReturn(profileResponse(" "));

        orderService.createOrder(createReq(PaymentMethod.COD, null));

        verify(notificationPublisher, never()).publishOrderCreated(any(), any());
    }

    @SuppressWarnings("unchecked")
    private ApiResponse<ProfileResponse> profileResponse(String email) {
        ProfileResponse profile = mock(ProfileResponse.class);
        when(profile.email()).thenReturn(email);
        ApiResponse<ProfileResponse> res = mock(ApiResponse.class);
        when(res.getResults()).thenReturn(profile);
        return res;
    }

    // =====================================================================
    // buyNow
    // =====================================================================

    @Test
    @DisplayName("buyNow: request null -> INVALID_REQUEST")
    void buyNow_nullRequest() {
        assertAppException(() -> orderService.buyNow(null), ErrorCode.INVALID_REQUEST);
    }

    @Test
    @DisplayName("buyNow: thiếu thông tin người nhận -> INVALID_REQUEST")
    void buyNow_missingReceiverInfo() {
        BuyNowRequest req = new BuyNowRequest(" ", "0900000000", "addr", null,
                PaymentMethod.COD, foodReq("p1", "M", 1));

        assertAppException(() -> orderService.buyNow(req), ErrorCode.INVALID_REQUEST);
    }

    @Test
    @DisplayName("buyNow: payment method null -> INVALID_PAYMENT_METHOD")
    void buyNow_nullPaymentMethod() {
        assertAppException(() -> orderService.buyNow(buyNowReq(null, foodReq("p1", "M", 1))),
                ErrorCode.INVALID_PAYMENT_METHOD);
    }

    @Test
    @DisplayName("buyNow: foodRequest sai (null / quantity 0 / quantity > 100 / thiếu size) -> INVALID_REQUEST")
    void buyNow_invalidFoodRequest() {
        assertAppException(() -> orderService.buyNow(buyNowReq(PaymentMethod.COD, null)),
                ErrorCode.INVALID_REQUEST);
        assertAppException(() -> orderService.buyNow(buyNowReq(PaymentMethod.COD, foodReq("p1", "M", 0))),
                ErrorCode.INVALID_REQUEST);
        assertAppException(() -> orderService.buyNow(buyNowReq(PaymentMethod.COD, foodReq("p1", "M", 101))),
                ErrorCode.INVALID_REQUEST);
        assertAppException(() -> orderService.buyNow(buyNowReq(PaymentMethod.COD, foodReq("p1", " ", 1))),
                ErrorCode.INVALID_REQUEST);
        assertAppException(() -> orderService.buyNow(buyNowReq(PaymentMethod.COD, foodReq("", "M", 1))),
                ErrorCode.INVALID_REQUEST);
        assertAppException(() -> orderService.buyNow(buyNowReq(PaymentMethod.COD, foodReq("p1", "M", null))),
                ErrorCode.INVALID_REQUEST);
    }

    @Test
    @DisplayName("buyNow: không tìm thấy sản phẩm -> PRODUCT_NOT_FOUND")
    @SuppressWarnings("unchecked")
    void buyNow_productNotFound() {
        ApiResponse<FoodSnapshotResponse> res = mock(ApiResponse.class);
        when(res.getResults()).thenReturn(null);
        when(productClient.getProduct("p1")).thenReturn(res);

        assertAppException(() -> orderService.buyNow(buyNowReq(PaymentMethod.COD, foodReq("p1", "M", 1))),
                ErrorCode.PRODUCT_NOT_FOUND);
    }

    @Test
    @DisplayName("buyNow: size không tồn tại -> INVALID_SIZE")
    void buyNow_sizeNotFound() {
        mockProduct(List.of("S", "M"), List.of(new BigDecimal("30000"), new BigDecimal("40000")));

        assertAppException(() -> orderService.buyNow(buyNowReq(PaymentMethod.COD, foodReq("p1", "XL", 1))),
                ErrorCode.INVALID_SIZE);
    }

    @Test
    @DisplayName("buyNow: số lượng size và price không khớp -> INVALID_SIZE")
    void buyNow_sizePriceMismatch() {
        mockProduct(List.of("S", "M"), List.of(new BigDecimal("30000")));

        assertAppException(() -> orderService.buyNow(buyNowReq(PaymentMethod.COD, foodReq("p1", "S", 1))),
                ErrorCode.INVALID_SIZE);
    }

    @Test
    @DisplayName("buyNow: giá <= 0 -> INVALID_PRODUCT_PRICE")
    void buyNow_invalidPrice() {
        mockProduct(List.of("S"), List.of(BigDecimal.ZERO));

        assertAppException(() -> orderService.buyNow(buyNowReq(PaymentMethod.COD, foodReq("p1", "S", 1))),
                ErrorCode.INVALID_PRODUCT_PRICE);
    }

    @Test
    @DisplayName("buyNow: COD thành công, lấy giá đúng theo size")
    void buyNow_cod_success() {
        mockProduct(List.of("S", "M"), List.of(new BigDecimal("30000"), new BigDecimal("40000")));
        mockSaveReturnsArg();
        when(profileClient.getMyProfile()).thenReturn(profileResponse("a@x.com"));

        OrderResponse result = orderService.buyNow(buyNowReq(PaymentMethod.COD, foodReq("p1", " M ", 3)));

        ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).save(captor.capture());
        Order saved = captor.getValue();

        assertThat(saved.getTotalAmount()).isEqualByComparingTo("120000");
        assertThat(saved.getItems()).hasSize(1);
        OrderItem item = saved.getItems().get(0);
        assertThat(item.getSize()).isEqualTo("M");
        assertThat(item.getUnitPrice()).isEqualByComparingTo("40000");
        assertThat(item.getQuantity()).isEqualTo(3);

        assertThat(result).isNotNull();
        verify(paymentClient, never()).createPayment(any());
        verify(cartClient, never()).clearMyCart(); // buyNow không đụng tới giỏ hàng
        verify(eventPublisher).publishEvent(any(OrderCreatedEvent.class));
    }

    @Test
    @DisplayName("buyNow: PAYOS trả checkoutUrl")
    void buyNow_payos_success() {
        mockProduct(List.of("S"), List.of(new BigDecimal("30000")));
        mockSaveReturnsArg();
        mockPayment("https://pay.os/abc");
        when(profileClient.getMyProfile()).thenReturn(profileResponse("a@x.com"));

        OrderResponse result = orderService.buyNow(buyNowReq(PaymentMethod.PAYOS, foodReq("p1", "S", 1)));

        assertThat(result.checkoutUrl()).isEqualTo("https://pay.os/abc");
    }

    // =====================================================================
    // getMyOrders / getMyOrder / getAllOrders
    // =====================================================================

    @Test
    @DisplayName("getMyOrders: trả về dữ liệu phân trang (page bắt đầu từ 1)")
    void getMyOrders_success() {
        Order o = order(OrderStatus.PENDING, PaymentMethod.COD, PaymentStatus.UNPAID);
        Page<Order> page = new PageImpl<>(List.of(o));
        when(orderRepository.findByUserId(eq(USER_ID), any(Pageable.class))).thenReturn(page);

        PageResponse<OrderResponse> result = orderService.getMyOrders(1, 10);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(orderRepository).findByUserId(eq(USER_ID), captor.capture());
        assertThat(captor.getValue().getPageNumber()).isZero();
        assertThat(captor.getValue().getPageSize()).isEqualTo(10);

        assertThat(result.getCurrentPage()).isEqualTo(1);
        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getData()).hasSize(1);
    }

    @Test
    @DisplayName("getMyOrders: repository trả null -> ORDER_IS_EMPTY")
    void getMyOrders_null() {
        when(orderRepository.findByUserId(eq(USER_ID), any(Pageable.class))).thenReturn(null);

        assertAppException(() -> orderService.getMyOrders(1, 10), ErrorCode.ORDER_IS_EMPTY);
    }

    @Test
    @DisplayName("getMyOrder: không thuộc về user -> ORDER_NOT_FOUND")
    void getMyOrder_notFound() {
        when(orderRepository.findByIdAndUserId("o1", USER_ID)).thenReturn(Optional.empty());

        assertAppException(() -> orderService.getMyOrder("o1"), ErrorCode.ORDER_NOT_FOUND);
    }

    @Test
    @DisplayName("getMyOrder: thành công")
    void getMyOrder_success() {
        Order o = order(OrderStatus.PENDING, PaymentMethod.COD, PaymentStatus.UNPAID);
        when(orderRepository.findByIdAndUserId("o1", USER_ID)).thenReturn(Optional.of(o));

        OrderResponse result = orderService.getMyOrder("o1");

        assertThat(result.id()).isEqualTo("o1");
        assertThat(result.orderCode()).isEqualTo("MEAL12345678");
    }

    @Test
    @DisplayName("getAllOrders: status null -> findAll; có status -> findByStatus")
    void getAllOrders_filter() {
        Page<Order> empty = new PageImpl<>(List.of());
        when(orderRepository.findAll(any(Pageable.class))).thenReturn(empty);
        when(orderRepository.findByStatus(eq(OrderStatus.PENDING), any(Pageable.class))).thenReturn(empty);

        orderService.getAllOrders(null, 1, 10);
        verify(orderRepository).findAll(any(Pageable.class));
        verify(orderRepository, never()).findByStatus(any(), any());

        orderService.getAllOrders(OrderStatus.PENDING, 1, 10);
        verify(orderRepository).findByStatus(eq(OrderStatus.PENDING), any(Pageable.class));
    }

    // =====================================================================
    // cancelMyOrder
    // =====================================================================

    @Test
    @DisplayName("cancelMyOrder: PENDING + chưa thanh toán -> CANCELLED và publish event")
    void cancel_success() {
        Order o = order(OrderStatus.PENDING, PaymentMethod.COD, PaymentStatus.UNPAID);
        when(orderRepository.findByIdAndUserId("o1", USER_ID)).thenReturn(Optional.of(o));

        orderService.cancelMyOrder("o1");

        assertThat(o.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        verify(eventPublisher).publishEvent(any(OrderStatusChangedEvent.class));
    }

    @Test
    @DisplayName("cancelMyOrder: đã PAID -> ORDER_CANNOT_CANCEL")
    void cancel_alreadyPaid() {
        Order o = order(OrderStatus.PENDING, PaymentMethod.PAYOS, PaymentStatus.PAID);
        when(orderRepository.findByIdAndUserId("o1", USER_ID)).thenReturn(Optional.of(o));

        assertAppException(() -> orderService.cancelMyOrder("o1"), ErrorCode.ORDER_CANNOT_CANCEL);

        assertThat(o.getStatus()).isEqualTo(OrderStatus.PENDING);
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    @DisplayName("cancelMyOrder: status không phải PENDING -> ORDER_CANNOT_CANCEL")
    void cancel_notPending() {
        Order o = order(OrderStatus.CONFIRMED, PaymentMethod.COD, PaymentStatus.UNPAID);
        when(orderRepository.findByIdAndUserId("o1", USER_ID)).thenReturn(Optional.of(o));

        assertAppException(() -> orderService.cancelMyOrder("o1"), ErrorCode.ORDER_CANNOT_CANCEL);
    }

    // =====================================================================
    // updateStatus
    // =====================================================================

    @Test
    @DisplayName("updateStatus: order không tồn tại -> ORDER_NOT_FOUND")
    void updateStatus_notFound() {
        when(orderRepository.findById("o1")).thenReturn(Optional.empty());

        assertAppException(() -> orderService.updateStatus("o1", OrderStatus.CONFIRMED),
                ErrorCode.ORDER_NOT_FOUND);
    }

    @Test
    @DisplayName("updateStatus: chuyển trạng thái không hợp lệ -> INVALID_ORDER_STATUS")
    void updateStatus_invalidTransition() {
        // CANCELLED -> COMPLETED gần như chắc chắn không hợp lệ; kiểm tra bằng assumeTrue cho an toàn
        assumeTrue(!OrderStatus.CANCELLED.canTransitionTo(OrderStatus.COMPLETED));
        Order o = order(OrderStatus.CANCELLED, PaymentMethod.COD, PaymentStatus.UNPAID);
        when(orderRepository.findById("o1")).thenReturn(Optional.of(o));

        assertAppException(() -> orderService.updateStatus("o1", OrderStatus.COMPLETED),
                ErrorCode.INVALID_ORDER_STATUS);

        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    @DisplayName("updateStatus: COD -> COMPLETED thì tự set PAID")
    void updateStatus_codCompleted_setsPaid() {
        OrderStatus from = findStatusThatCanTransitionTo(OrderStatus.COMPLETED);
        Order o = order(from, PaymentMethod.COD, PaymentStatus.UNPAID);
        when(orderRepository.findById("o1")).thenReturn(Optional.of(o));

        orderService.updateStatus("o1", OrderStatus.COMPLETED);

        assertThat(o.getStatus()).isEqualTo(OrderStatus.COMPLETED);
        assertThat(o.getPaymentStatus()).isEqualTo(PaymentStatus.PAID);
        verify(eventPublisher).publishEvent(any(OrderStatusChangedEvent.class));
    }

    @Test
    @DisplayName("updateStatus: PAYOS -> COMPLETED không tự đổi paymentStatus")
    void updateStatus_payosCompleted_keepsPaymentStatus() {
        OrderStatus from = findStatusThatCanTransitionTo(OrderStatus.COMPLETED);
        Order o = order(from, PaymentMethod.PAYOS, PaymentStatus.UNPAID);
        when(orderRepository.findById("o1")).thenReturn(Optional.of(o));

        orderService.updateStatus("o1", OrderStatus.COMPLETED);

        assertThat(o.getPaymentStatus()).isEqualTo(PaymentStatus.UNPAID);
    }

    /** Tìm 1 status có thể chuyển sang `target` theo đúng rule của enum (không phụ thuộc workflow cụ thể). */
    private OrderStatus findStatusThatCanTransitionTo(OrderStatus target) {
        for (OrderStatus s : OrderStatus.values()) {
            if (s != target && s.canTransitionTo(target)) {
                return s;
            }
        }
        assumeTrue(false, "Không có status nào chuyển được sang " + target);
        return null;
    }

    // =====================================================================
    // confirmPayment
    // =====================================================================

    @Test
    @DisplayName("confirmPayment: PAYOS + PENDING -> PAID & CONFIRMED")
    void confirmPayment_success() {
        Order o = order(OrderStatus.PENDING, PaymentMethod.PAYOS, PaymentStatus.UNPAID);
        when(orderRepository.findById("o1")).thenReturn(Optional.of(o));

        OrderResponse result = orderService.confirmPayment("o1");

        assertThat(o.getPaymentStatus()).isEqualTo(PaymentStatus.PAID);
        assertThat(o.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
        assertThat(result).isNotNull();
        verify(eventPublisher).publishEvent(any(OrderStatusChangedEvent.class));
    }

    @Test
    @DisplayName("confirmPayment: status khác PENDING thì chỉ đổi paymentStatus")
    void confirmPayment_nonPending_keepsStatus() {
        Order o = order(OrderStatus.CONFIRMED, PaymentMethod.PAYOS, PaymentStatus.UNPAID);
        when(orderRepository.findById("o1")).thenReturn(Optional.of(o));

        orderService.confirmPayment("o1");

        assertThat(o.getPaymentStatus()).isEqualTo(PaymentStatus.PAID);
        assertThat(o.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
    }

    @Test
    @DisplayName("confirmPayment: COD / đã PAID / đã CANCELLED -> INVALID_PAYMENT_OPERATION")
    void confirmPayment_invalidOperations() {
        Order cod = order(OrderStatus.PENDING, PaymentMethod.COD, PaymentStatus.UNPAID);
        Order paid = order(OrderStatus.PENDING, PaymentMethod.PAYOS, PaymentStatus.PAID);
        Order cancelled = order(OrderStatus.CANCELLED, PaymentMethod.PAYOS, PaymentStatus.UNPAID);

        when(orderRepository.findById("cod")).thenReturn(Optional.of(cod));
        when(orderRepository.findById("paid")).thenReturn(Optional.of(paid));
        when(orderRepository.findById("cancelled")).thenReturn(Optional.of(cancelled));

        assertAppException(() -> orderService.confirmPayment("cod"), ErrorCode.INVALID_PAYMENT_OPERATION);
        assertAppException(() -> orderService.confirmPayment("paid"), ErrorCode.INVALID_PAYMENT_OPERATION);
        assertAppException(() -> orderService.confirmPayment("cancelled"), ErrorCode.INVALID_PAYMENT_OPERATION);

        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    @DisplayName("confirmPayment: order không tồn tại -> ORDER_NOT_FOUND")
    void confirmPayment_notFound() {
        when(orderRepository.findById("x")).thenReturn(Optional.empty());

        assertAppException(() -> orderService.confirmPayment("x"), ErrorCode.ORDER_NOT_FOUND);
    }
}
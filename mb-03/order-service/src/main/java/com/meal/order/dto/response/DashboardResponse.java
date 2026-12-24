package com.meal.order.dto.response;

import java.math.BigDecimal;
import java.util.List;

public record DashboardResponse(
        BigDecimal paidRevenue,
        long paidOrders,
        long todayOrders,
        long pendingOrders,
        long completedOrders,
        List<Hour> hours,
        List<TopItem> topItems,
        List<OrderResponse> latestOrders) {

    public record Hour(int hour, long orders, BigDecimal revenue) {}

    public record TopItem(String productId, String name, long quantity) {}
}

package com.meal.notification.controller;

import com.meal.contract.event.NotificationEvent;
import com.meal.notification.dto.request.SendEmailRequest;
import com.meal.notification.service.EmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationControllerTest {

    @Mock
    private EmailService emailService;

    @InjectMocks
    private NotificationController notificationController;

    private NotificationEvent event;

    @BeforeEach
    void setUp() {
        event = org.mockito.Mockito.mock(NotificationEvent.class);
        when(event.getRecipient()).thenReturn("recipient@example.com");
        when(event.getBody()).thenReturn("<h1>Order created</h1>");
    }

    @Test
    @DisplayName("TC03 - Nhận sự kiện tạo đơn và gửi email với dữ liệu từ event")
    void listenCreateOrder_sendsEmailUsingEventData() {
        when(event.getSubject()).thenReturn("Order notification");
        notificationController.listenCreateOrder(event);

        ArgumentCaptor<SendEmailRequest> captor =
                ArgumentCaptor.forClass(SendEmailRequest.class);
        verify(emailService, times(1)).sendEmail(captor.capture());

        SendEmailRequest actual = captor.getValue();
        assertEquals("Order notification", actual.getSubject());
        assertEquals("<h1>Order created</h1>", actual.getHtmlContent());
        assertEquals(1, actual.getTo().size());
        assertEquals("recipient@example.com", actual.getTo().get(0).getEmail());
        verifyNoMoreInteractions(emailService);
    }

    @Test
    @DisplayName("TC04 - Nhận sự kiện đặt lại mật khẩu và dùng tiêu đề cố định")
    void listenResetPassword_sendsResetEmail() {
        notificationController.listenResetPassword(event);

        ArgumentCaptor<SendEmailRequest> captor =
                ArgumentCaptor.forClass(SendEmailRequest.class);
        verify(emailService, times(1)).sendEmail(captor.capture());

        SendEmailRequest actual = captor.getValue();
        assertEquals("Reset Password", actual.getSubject());
        assertEquals("<h1>Order created</h1>", actual.getHtmlContent());
        assertEquals(1, actual.getTo().size());
        assertEquals("recipient@example.com", actual.getTo().get(0).getEmail());
        verifyNoMoreInteractions(emailService);
    }
}

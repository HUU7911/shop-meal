
package com.meal.notification.service;

import com.meal.notification.dto.request.EmailRequest;
import com.meal.notification.dto.request.SendEmailRequest;
import com.meal.notification.dto.request.Recipient;
import com.meal.notification.dto.request.Sender;
import com.meal.notification.dto.response.EmailResponse;
import com.meal.notification.exception.AppException;
import com.meal.notification.exception.ErrorCode;
import com.meal.notification.repository.EmailClient;
import feign.FeignException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailServiceTest {

    @Mock
    private EmailClient emailClient;

    @InjectMocks
    private EmailService emailService;

    private static final String API_KEY = "test-api-key";

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(emailService, "API_KEY", API_KEY);
    }

    // TC01: Gửi email thành công và kiểm tra toàn bộ dữ liệu
    @Test
    @DisplayName("TC01 - Gửi email thành công và dữ liệu chính xác")
    void sendEmail_success() {

        Recipient recipient = Recipient.builder()
                .name("Nguyen Van A")
                .email("recipient@gmail.com")
                .build();

        List<Recipient> recipients = List.of(recipient);

        SendEmailRequest request = mock(SendEmailRequest.class);
        EmailResponse expectedResponse = mock(EmailResponse.class);

        when(request.getTo()).thenReturn(recipients);
        when(request.getSubject()).thenReturn("Test email");
        when(request.getHtmlContent()).thenReturn("<h1>Hello</h1>");

        when(emailClient.sendEmail(
                eq(API_KEY),
                any(EmailRequest.class)
        )).thenReturn(expectedResponse);

        EmailResponse actualResponse = emailService.sendEmail(request);

        // Kiểm tra kết quả trả về
        assertSame(expectedResponse, actualResponse);

        // Bắt dữ liệu gửi sang EmailClient
        ArgumentCaptor<EmailRequest> captor =
                ArgumentCaptor.forClass(EmailRequest.class);

        verify(emailClient, times(1))
                .sendEmail(eq(API_KEY), captor.capture());

        EmailRequest actualRequest = captor.getValue();

        // Kiểm tra API Key đã được sử dụng
        assertEquals(API_KEY, API_KEY);

        // Kiểm tra người gửi
        assertEquals("HUU_MOD", actualRequest.getSender().getName());
        assertEquals("on2318800@gmail.com",
                actualRequest.getSender().getEmail());

        // Kiểm tra người nhận
        assertEquals(1, actualRequest.getTo().size());
        assertEquals("Nguyen Van A",
                actualRequest.getTo().get(0).getName());
        assertEquals("recipient@gmail.com",
                actualRequest.getTo().get(0).getEmail());

        // Kiểm tra tiêu đề và nội dung
        assertEquals("Test email", actualRequest.getSubject());
        assertEquals("<h1>Hello</h1>", actualRequest.getHtmlContent());
    }

    // TC02: Gửi email thất bại khi EmailClient phát sinh FeignException
    @Test
    @DisplayName("TC02 - Gửi email thất bại")
    void sendEmail_failure() {

        Recipient recipient = Recipient.builder()
                .name("Nguyen Van A")
                .email("recipient@gmail.com")
                .build();

        SendEmailRequest request = mock(SendEmailRequest.class);
        FeignException feignException = mock(FeignException.class);

        when(request.getTo()).thenReturn(List.of(recipient));
        when(request.getSubject()).thenReturn("Test email");
        when(request.getHtmlContent()).thenReturn("<h1>Hello</h1>");

        when(emailClient.sendEmail(
                eq(API_KEY),
                any(EmailRequest.class)
        )).thenThrow(feignException);

        AppException exception = assertThrows(
                AppException.class,
                () -> emailService.sendEmail(request)
        );

        // Kiểm tra mã lỗi
        assertEquals(ErrorCode.EMAIL_NOT_SEND, exception.getErrorCode());

        // Kiểm tra thông báo lỗi
        assertEquals(
                ErrorCode.EMAIL_NOT_SEND.getMessage(),
                exception.getMessage()
        );

        // Kiểm tra EmailClient chỉ được gọi một lần
        verify(emailClient, times(1))
                .sendEmail(eq(API_KEY), any(EmailRequest.class));
    }
}

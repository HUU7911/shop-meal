package com.meal.notification.service;

import com.meal.notification.dto.request.EmailRequest;
import com.meal.notification.dto.request.SendEmailRequest;
import com.meal.notification.dto.request.Sender;
import com.meal.notification.dto.response.EmailResponse;
import com.meal.notification.exception.AppException;
import com.meal.notification.exception.ErrorCode;
import com.meal.notification.repository.httpclient.EmailClient;
import feign.FeignException;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class EmailService {

    EmailClient emailClient;

    @NonFinal
    @Value("${brev.apiKey}")
    String API_KEY;

    @NonFinal
    @Value("${brev.sender.name}")
    String NAME;

    @NonFinal
    @Value("${brev.sender.email}")
    String EMAIL;

    public EmailResponse sendEmail(SendEmailRequest request) {

        EmailRequest emailRequest = EmailRequest.builder()
                .sender(Sender.builder()
                        .name(NAME)
                        .email(EMAIL)
                        .build())
                .to(request.getTo())
                .subject(request.getSubject())
                .htmlContent(request.getHtmlContent())
                .build();
        try {
            return emailClient.sendEmail(API_KEY, emailRequest);
        }catch (FeignException e) {
            throw new AppException(ErrorCode.EMAIL_NOT_SEND);
        }
    }
}

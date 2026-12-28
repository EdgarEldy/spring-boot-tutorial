package com.edgareldy.springboottutorial.service.impl;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.edgareldy.springboottutorial.entity.user.AppUser;
import com.edgareldy.springboottutorial.service.EmailService;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.retry.annotation.EnableRetry;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.thymeleaf.spring6.SpringTemplateEngine;

/**
 * Checks that a failed SMTP send is retried through the Spring Retry proxy.
 * <p>
 * Created edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-boot-tutorial
 */
@SpringJUnitConfig(EmailRetryTest.Config.class)
@TestPropertySource(properties = {"app.frontend-url=http://localhost:4200", "app.mail.retry.delay-ms=1"})
class EmailRetryTest {

    @Configuration
    @EnableRetry
    @Import(EmailServiceImpl.class)
    static class Config {
    }

    @Autowired
    private EmailService emailService;

    @MockitoBean
    private JavaMailSender mailSender;

    @MockitoBean
    private SpringTemplateEngine templateEngine;

    @Test
    void _01_ShouldRetryUntilTheServerAccepts() {
        when(mailSender.createMimeMessage()).thenReturn(new MimeMessage((Session) null));
        when(templateEngine.process(any(String.class), any())).thenReturn("<p>hi</p>");
        doThrow(new MailSendException("down")).doThrow(new MailSendException("down")).doNothing()
                .when(mailSender).send(any(MimeMessage.class));

        emailService.sendActivationEmail(
                AppUser.builder().username("ada").email("ada@example.com").build(), "123456");

        verify(mailSender, times(3)).send(any(MimeMessage.class));
    }
}

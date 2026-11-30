package org.daivu.blogsystem.notification;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@ConditionalOnProperty(name = "app.mail.enabled", havingValue = "false", matchIfMissing = true)
public class LoggingMailService implements MailService {

    @Override
    public void send(String to, String subject, String body) {
        log.info("[MAIL disabled] to={} | subject={} | body={}", to, subject, body);
    }
}

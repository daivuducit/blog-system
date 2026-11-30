package org.daivu.blogsystem.notification;

public interface MailService {

    void send(String to, String subject, String body);
}

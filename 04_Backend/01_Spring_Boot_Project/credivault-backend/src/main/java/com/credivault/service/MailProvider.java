package com.credivault.service;

public interface MailProvider {

    void send(MailMessage message);

    String name();
}

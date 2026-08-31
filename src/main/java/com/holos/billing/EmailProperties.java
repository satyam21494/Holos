package com.holos.billing;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** {@code spring.mail.*} (host/port/username/password) configures the {@code JavaMailSender} bean
 * Spring Boot's own mail auto-configuration provides -- this class only adds what that
 * auto-configuration doesn't: the address a real email should claim to be from. */
@ConfigurationProperties(prefix = "agent.email")
public class EmailProperties {

    private String fromAddress = "billing@holos.co.in";

    public String getFromAddress() {
        return fromAddress;
    }

    public void setFromAddress(String fromAddress) {
        this.fromAddress = fromAddress;
    }
}

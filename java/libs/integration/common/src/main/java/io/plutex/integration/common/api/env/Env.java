package io.plutex.integration.common.api.env;

import java.util.Objects;

/**
 * {@code Env} is the root configuration object for application properties.
 *
 * <p>After binding, {@link #validate()} checks that each required configuration section is present
 * and delegates validation of its settings to that section.
 */
public final class Env {
  private MessagingEnv messaging;

  public MessagingEnv getMessaging() {
    return messaging;
  }

  public void setMessaging(MessagingEnv messaging) {
    this.messaging = messaging;
  }

  public void validate() {
    Objects.requireNonNull(messaging, "messaging env is required").validate();
  }
}

package io.plutex.core.message.broker.adapter.in.consumer;

import io.plutex.core.message.controller.adapter.in.MessageController;
import java.io.Closeable;
import java.util.Objects;

abstract class AbstractMessageConsumer<Message> implements Closeable {
  protected final MessageController<Message> messageController;

  protected AbstractMessageConsumer(MessageController<Message> messageController) {
    this.messageController = Objects.requireNonNull(messageController);
  }
}

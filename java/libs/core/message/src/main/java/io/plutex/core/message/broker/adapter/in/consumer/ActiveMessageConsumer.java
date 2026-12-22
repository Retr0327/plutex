package io.plutex.core.message.broker.adapter.in.consumer;

import io.plutex.core.message.controller.adapter.in.MessageController;

public abstract class ActiveMessageConsumer<Message> extends AbstractMessageConsumer<Message>
    implements Runnable {
  protected ActiveMessageConsumer(MessageController<Message> messageController) {
    super(messageController);
  }
}

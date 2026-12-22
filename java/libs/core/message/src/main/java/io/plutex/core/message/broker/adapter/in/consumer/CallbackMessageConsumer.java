package io.plutex.core.message.broker.adapter.in.consumer;

import io.plutex.core.message.controller.adapter.in.MessageController;

public abstract class CallbackMessageConsumer<Message> extends AbstractMessageConsumer<Message> {
  protected CallbackMessageConsumer(MessageController<Message> messageController) {
    super(messageController);
  }

  public abstract void subscribe();
}

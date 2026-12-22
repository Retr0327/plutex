package io.plutex.core.message.broker.adapter.out.producer;

import java.io.Closeable;

public interface MessageProducer<Message> extends Closeable {
  void post(Message message);
}

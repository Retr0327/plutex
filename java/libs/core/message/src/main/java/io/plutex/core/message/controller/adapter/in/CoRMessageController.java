package io.plutex.core.message.controller.adapter.in;

/**
 * {@code CoRMessageController} is a {@link MessageController} that can be linked into a chain of
 * responsibility: each controller handles the messages it is responsible for and passes the others
 * to {@link #next}.
 *
 * <p>The failure contract of {@link MessageController} applies to the whole chain. An exception
 * thrown by any controller in the chain must be left to propagate to the message consumer, which
 * then retries the message from the first controller of the chain. Every controller in the chain
 * must therefore be idempotent.
 *
 * @param <Message> the type of message delivered by the consumer
 */
public abstract class CoRMessageController<Message> implements MessageController<Message> {
  protected CoRMessageController<Message> next;

  public CoRMessageController() {
    this.next = null;
  }

  public void setNext(CoRMessageController<Message> next) {
    this.next = next;
  }

  public boolean hasNext() {
    return null != next;
  }
}

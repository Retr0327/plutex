package io.plutex.core.ddd.usecase.port.in.interactor;

/**
 * {@code Reconciler} represents an application service that reconciles system state to ensure
 * consistency with defined business rules.
 *
 * @param <Context> the type of input required to perform the reconciliation
 * @param <Report> the type of output produced as the reconciliation result
 */
public interface Reconciler<Context, Report> {
  Report reconcile(Context context);

  static Reconciler.NullContext getNullContext() {
    return new Reconciler.NullContext();
  }

  final class NullContext {}
}

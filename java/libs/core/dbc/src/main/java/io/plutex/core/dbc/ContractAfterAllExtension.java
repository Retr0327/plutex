package io.plutex.core.dbc;

import org.junit.jupiter.api.extension.AfterAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

/** {@code ContractAfterAllExtension} is a class for generating documentations. */
public class ContractAfterAllExtension implements AfterAllCallback {
  @Override
  public void afterAll(ExtensionContext extensionContext) throws Exception {
    var keys = Contract.runtime.keySet();
    for (var key : keys) {
      System.out.println(key);
      for (var eachContract : Contract.runtime.get(key)) {
        System.out.println(eachContract);
      }
      System.out.println();
    }
  }
}

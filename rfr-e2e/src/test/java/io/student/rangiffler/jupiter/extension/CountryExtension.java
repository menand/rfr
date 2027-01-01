package io.student.rangiffler.jupiter.extension;

import io.student.rangiffler.data.fixture.CountryFixture;
import io.student.rangiffler.jupiter.annotation.TemporaryCountry;
import java.util.UUID;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolver;

public final class CountryExtension implements ParameterResolver {
  private static final ExtensionContext.Namespace NAMESPACE =
      ExtensionContext.Namespace.create(CountryExtension.class);

  @Override
  public boolean supportsParameter(ParameterContext parameter, ExtensionContext context) {
    return parameter.getParameter().getType() == String.class
        && parameter.isAnnotated(TemporaryCountry.class)
        && context.getTestMethod().filter(parameter.getDeclaringExecutable()::equals).isPresent();
  }

  @Override
  public String resolveParameter(ParameterContext parameter, ExtensionContext context) {
    String code = UUID.randomUUID().toString();
    String name = "RFR " + code;
    CountryFixture fixture = new CountryFixture(code, name);
    context.getStore(NAMESPACE).put(parameter.getIndex(), fixture);
    fixture.create();
    return name;
  }
}

package io.student.rangiffler.jupiter.extension;

import com.microsoft.playwright.impl.junit.PageExtension;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.ApiLogin;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.session.TokenLogin;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.extension.BeforeTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtensionConfigurationException;
import org.junit.jupiter.api.extension.ExtensionContext;

public final class ApiLoginExtension implements BeforeTestExecutionCallback {
  @Override
  public void beforeTestExecution(ExtensionContext context) {
    Method method = context.getRequiredTestMethod();
    Parameter[] parameters = method.getParameters();
    List<Integer> indexes = IntStream.range(0, parameters.length)
        .filter(index -> parameters[index].isAnnotationPresent(ApiLogin.class))
        .boxed()
        .toList();
    if (indexes.size() > 1) {
      throw new ExtensionConfigurationException(
          "Test " + method.getName() + " has " + indexes.size() + " @ApiLogin parameters while the main browser context signs in one user"
      );
    }
    indexes.forEach(index -> signIn(context, method, parameters[index], index));
  }

  private static void signIn(ExtensionContext context, Method method, Parameter parameter, int index) {
    if (parameter.getType() != TestUser.class || !parameter.isAnnotationPresent(User.class)) {
      throw new ExtensionConfigurationException(
          "Parameter " + index + " of test " + method.getName() + " needs @ApiLogin @User TestUser"
      );
    }
    new TokenLogin(UserExtension.user(context, index)).signIn(PageExtension.getOrCreatePage(context));
  }
}

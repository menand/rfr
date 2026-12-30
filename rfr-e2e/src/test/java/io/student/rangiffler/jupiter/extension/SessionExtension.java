package io.student.rangiffler.jupiter.extension;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Tracing;
import com.microsoft.playwright.impl.junit.BrowserExtension;
import io.qameta.allure.junitplatform.AllureJunitPlatform;
import io.student.rangiffler.data.TearDown;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.session.GuestSession;
import io.student.rangiffler.session.UserSession;
import io.student.rangiffler.session.fixture.AllureSessionFixture;
import io.student.rangiffler.session.fixture.GuestSessionFixture;
import io.student.rangiffler.session.fixture.SessionFixture;
import io.student.rangiffler.session.fixture.UserSessionFixture;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Parameter;
import java.util.Optional;
import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.BeforeTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtensionConfigurationException;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.jupiter.api.extension.ParameterResolver;

public final class SessionExtension implements BeforeTestExecutionCallback, AfterTestExecutionCallback, ParameterResolver {
  private static final ExtensionContext.Namespace NAMESPACE =
      ExtensionContext.Namespace.create(SessionExtension.class);

  @Override
  public void beforeTestExecution(ExtensionContext context) {
    Parameter[] parameters = context.getRequiredTestMethod().getParameters();
    for (int index = 0; index < parameters.length; index++) {
      if (parameters[index].isAnnotationPresent(Session.class)) {
        createSession(context, parameters[index], index);
      }
    }
  }

  @Override
  public void afterTestExecution(ExtensionContext context) {
    TearDown cleanup = new TearDown();
    for (int index = 0; index < context.getRequiredTestMethod().getParameterCount(); index++) {
      Tracing tracing = context.getStore(NAMESPACE).remove("trace-" + index, Tracing.class);
      if (tracing != null) {
        String attachment = "Playwright trace (session " + index + ")";
        cleanup = cleanup.with(() -> {
          try {
            BrowserTraceExtension.stop(tracing, attachment, context);
          } catch (IOException failure) {
            throw new UncheckedIOException(failure);
          }
        });
      }
    }
    cleanup.run();
  }

  @Override
  public boolean supportsParameter(ParameterContext parameter, ExtensionContext context) {
    Class<?> type = parameter.getParameter().getType();
    return (type == GuestSession.class || type == UserSession.class)
        && parameter.isAnnotated(Session.class)
        && context.getTestMethod().filter(parameter.getDeclaringExecutable()::equals).isPresent();
  }

  @Override
  public Object resolveParameter(ParameterContext parameter, ExtensionContext context) {
    SessionFixture<?> fixture = context.getStore(NAMESPACE).get(key(parameter.getIndex()), SessionFixture.class);
    if (fixture == null) {
      throw new ParameterResolutionException(
          "No session was created for parameter " + parameter.getIndex() + " of " + context.getRequiredTestMethod());
    }
    return fixture.session();
  }

  private static void createSession(ExtensionContext context, Parameter parameter, int index) {
    boolean annotated = parameter.isAnnotationPresent(User.class);
    Class<?> expected = annotated ? UserSession.class : GuestSession.class;
    if (parameter.getType() != expected) {
      throw new ExtensionConfigurationException(
          "@Session expects GuestSession without @User or UserSession with @User, got "
              + (annotated ? "@User " : "") + parameter.getType().getSimpleName()
              + " in parameter " + index + " of " + context.getRequiredTestMethod());
    }

    TestUser user = annotated ? UserExtension.user(context, index) : null;
    boolean useStubs = parameter.getAnnotation(Session.class).useStubs();
    BrowserContext browser = BrowserExtension.getOrCreateBrowser(context)
        .newContext(new BrowserOptions().getOptions().contextOptions);
    SessionFixture<?> fixture = registerSession(browser, context, index, user, useStubs);
    if (!context.getTags().contains("probe-target")) {
      Tracing tracing = browser.tracing();
      BrowserTraceExtension.start(tracing);
      context.getStore(NAMESPACE).put("trace-" + index, tracing);
    }
    fixture.create();
  }

  static SessionFixture<?> registerSession(BrowserContext browser, ExtensionContext context, int index,
                                           TestUser user, boolean useStubs) {
    try {
      BrowserTimeoutExtension.apply(browser);
      ThemeExtension.mode(context).ifPresent(mode -> ThemeExtension.apply(browser, mode));
      Optional<GqlStubs> stubs = useStubs
          ? Optional.of(new GqlStubs(browser)) : Optional.empty();
      SessionFixture<?> origin = user != null
          ? new UserSessionFixture(browser, user, stubs)
          : new GuestSessionFixture(browser, stubs);
      SessionFixture<?> fixture = new AllureSessionFixture<>(origin, user != null ? user.username() : "guest",
          AllureJunitPlatform.scopeKey(context.getUniqueId()));
      context.getStore(NAMESPACE).put(key(index), fixture);
      return fixture;
    } catch (RuntimeException | Error failure) {
      try (browser) {
        throw failure;
      }
    }
  }

  private static String key(int index) {
    return "session-" + index;
  }
}

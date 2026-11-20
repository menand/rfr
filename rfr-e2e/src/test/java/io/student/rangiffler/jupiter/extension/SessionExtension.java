package io.student.rangiffler.jupiter.extension;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Tracing;
import com.microsoft.playwright.impl.junit.BrowserExtension;
import io.qameta.allure.junitplatform.AllureJunitPlatform;
import io.student.rangiffler.data.TearDown;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.Theme;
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

public final class SessionExtension
    implements BeforeTestExecutionCallback, AfterTestExecutionCallback, ParameterResolver {
  private static final ExtensionContext.Namespace NAMESPACE =
      ExtensionContext.Namespace.create(SessionExtension.class);

  @Override
  public void beforeTestExecution(ExtensionContext context) {
    Parameter[] parameters = context.getRequiredTestMethod().getParameters();
    for (int index = 0; index < parameters.length; index++) {
      if (parameters[index].isAnnotationPresent(Session.class)) {
        SessionFixture<?> fixture = fixture(context, parameters[index], index);
        context.getStore(NAMESPACE).put(key(index), fixture);
        fixture.create();
      }
    }
  }

  @Override
  public void afterTestExecution(ExtensionContext context) {
    TearDown steps = new TearDown();
    int count = context.getRequiredTestMethod().getParameterCount();
    for (int index = 0; index < count; index++) {
      Tracing tracing = context.getStore(NAMESPACE).get(trace(index), Tracing.class);
      if (tracing != null) {
        String attachment = "Playwright trace (session " + index + ")";
        steps = steps.with(() -> stop(tracing, attachment, context));
      }
    }
    steps.run();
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

  private static SessionFixture<?> fixture(ExtensionContext context, Parameter parameter, int index) {
    boolean annotated = parameter.isAnnotationPresent(User.class);
    boolean stubbed = parameter.getAnnotation(Session.class).useStubs();
    if (parameter.getType() == GuestSession.class && !annotated) {
      BrowserContext browser = browserContext(context, index);
      return new AllureSessionFixture<>(new GuestSessionFixture(browser, stubs(browser, stubbed)), "guest",
          AllureJunitPlatform.scopeKey(context.getUniqueId()));
    }
    if (parameter.getType() == UserSession.class && annotated) {
      TestUser user = UserExtension.user(context, index);
      BrowserContext browser = browserContext(context, index);
      return new AllureSessionFixture<>(new UserSessionFixture(browser, user, stubs(browser, stubbed)),
          user.username(), AllureJunitPlatform.scopeKey(context.getUniqueId()));
    }
    throw new ExtensionConfigurationException(
        "@Session expects GuestSession without @User or UserSession with @User, got "
            + (annotated ? "@User " : "") + parameter.getType().getSimpleName()
            + " in parameter " + index + " of " + context.getRequiredTestMethod());
  }

  private static BrowserContext browserContext(ExtensionContext context, int index) {
    Optional<Theme.Mode> mode = ThemeExtension.mode(context);
    Browser.NewContextOptions options = new BrowserOptions().getOptions().contextOptions;
    mode.ifPresent(theme -> options.setColorScheme(theme.scheme()));
    BrowserContext browser = BrowserExtension.getOrCreateBrowser(context).newContext(options);
    mode.ifPresent(theme -> browser.addInitScript(theme.script()));
    BrowserTimeoutExtension.apply(browser);
    BrowserTraceExtension.start(browser.tracing());
    context.getStore(NAMESPACE).put(trace(index), browser.tracing());
    return browser;
  }

  private static Optional<GqlStubs> stubs(BrowserContext browser, boolean stubbed) {
    return stubbed ? Optional.of(new GqlStubs(browser)) : Optional.empty();
  }

  private static void stop(Tracing tracing, String attachment, ExtensionContext context) {
    try {
      BrowserTraceExtension.stop(tracing, attachment, context);
    } catch (IOException failure) {
      throw new UncheckedIOException("Trace " + attachment + " was not saved", failure);
    }
  }

  private static String key(int index) {
    return "session-" + index;
  }

  private static String trace(int index) {
    return "trace-" + index;
  }
}

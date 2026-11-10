package io.student.rangiffler.jupiter.annotation;

import com.microsoft.playwright.options.ColorScheme;
import io.student.rangiffler.jupiter.extension.ThemeExtension;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.junit.jupiter.api.extension.ExtendWith;

@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@ExtendWith(ThemeExtension.class)
public @interface Theme {
  Mode value();

  enum Mode {
    LIGHT("light", ColorScheme.LIGHT),
    DARK("dark", ColorScheme.DARK);

    private final String stored;
    private final ColorScheme scheme;

    Mode(String stored, ColorScheme scheme) {
      this.stored = stored;
      this.scheme = scheme;
    }

    public ColorScheme scheme() {
      return scheme;
    }

    public String script() {
      return "window.localStorage.setItem('mui-mode', '" + stored + "');";
    }

    @Override
    public String toString() {
      return stored;
    }
  }
}

package io.student.rangiffler.jupiter.annotation;

import io.student.rangiffler.domain.Authority;
import io.student.rangiffler.jupiter.extension.UserExtension;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.junit.jupiter.api.extension.ExtendWith;

@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
@ExtendWith(UserExtension.class)
public @interface User {
  Authority[] authorities() default {Authority.READ, Authority.WRITE};

  int friends() default 0;

  int incomeInvitations() default 0;

  int outcomeInvitations() default 0;
}

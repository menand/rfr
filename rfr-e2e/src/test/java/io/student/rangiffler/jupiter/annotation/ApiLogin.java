package io.student.rangiffler.jupiter.annotation;

import io.student.rangiffler.jupiter.extension.ApiLoginExtension;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.junit.jupiter.api.extension.ExtendWith;

@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
@ExtendWith(ApiLoginExtension.class)
public @interface ApiLogin {
}

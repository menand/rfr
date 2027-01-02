package io.student.rangiffler.http;

import com.atlassian.oai.validator.OpenApiInteractionValidator;
import com.atlassian.oai.validator.model.Request;
import com.atlassian.oai.validator.model.SimpleResponse;
import com.atlassian.oai.validator.report.LevelResolver;
import com.atlassian.oai.validator.report.ValidationReport;
import java.util.List;
import java.util.Optional;
import okhttp3.Response;

public final class OpenApiSpec {
  private final String resource;
  private final OpenApiInteractionValidator validator;

  public OpenApiSpec(String resource) {
    this(
        resource,
        OpenApiInteractionValidator.createForSpecificationUrl(
            Optional.ofNullable(OpenApiSpec.class.getClassLoader().getResource(resource))
                .orElseThrow(() -> new IllegalArgumentException("OpenAPI spec " + resource + " is not on the test classpath"))
                .toString()
        ).withLevelResolver(
            LevelResolver.create()
                .withLevel("validation.schema.additionalProperties", ValidationReport.Level.IGNORE)
                .build()
        ).build()
    );
  }

  private OpenApiSpec(String resource, OpenApiInteractionValidator validator) {
    this.resource = resource;
    this.validator = validator;
  }

  @Override
  public String toString() {
    return resource;
  }

  List<String> violations(Response raw, String content) {
    SimpleResponse.Builder response = new SimpleResponse.Builder(raw.code());
    raw.headers().toMultimap().forEach(response::withHeader);
    if (!content.isEmpty()) {
      response.withBody(content);
    }
    return validator.validateResponse(
            raw.request().url().encodedPath(),
            Request.Method.valueOf(raw.request().method()),
            response.build()
        )
        .getMessages()
        .stream()
        .filter(message -> message.getLevel() == ValidationReport.Level.ERROR)
        .map(message -> message.getKey() + ": " + message.getMessage())
        .toList();
  }
}

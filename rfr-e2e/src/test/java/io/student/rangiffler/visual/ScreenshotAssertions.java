package io.student.rangiffler.visual;

import com.github.romankh3.image.comparison.ImageComparison;
import com.github.romankh3.image.comparison.model.ImageComparisonResult;
import com.github.romankh3.image.comparison.model.ImageComparisonState;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Locale;
import javax.imageio.ImageIO;

public final class ScreenshotAssertions {
  private final BaselineStore store;
  private final double tolerance;

  public ScreenshotAssertions(BaselineStore store) {
    this(store, 0);
  }

  public ScreenshotAssertions(BaselineStore store, double tolerance) {
    this.store = store;
    this.tolerance = tolerance;
  }

  public void assertMatches(String name, byte[] screenshot) {
    byte[] baseline = store.read(name).orElseThrow(() -> new MissingBaselineException(
        "Baseline screenshot " + name + ".png is missing in " + store
            + ", save the approved screenshot there and rerun the test"));
    BufferedImage expected = image(baseline, "baseline screenshot " + name);
    BufferedImage actual = image(screenshot, "screenshot " + name);
    ImageComparisonResult result = new ImageComparison(expected, actual)
        .setAllowingPercentOfDifferentPixels(tolerance)
        .compareImages();
    if (result.getImageComparisonState() == ImageComparisonState.SIZE_MISMATCH) {
      throw new ScreenshotMismatchError("Screenshot " + name + " is " + size(actual)
          + " while its baseline in " + store + " is " + size(expected),
          new ScreenshotDiff(name, baseline, screenshot, screenshot));
    }
    if (result.getImageComparisonState() == ImageComparisonState.MISMATCH) {
      throw new ScreenshotMismatchError(String.format(Locale.ROOT,
          "Screenshot %s differs from its baseline in %s: more than %.2f%% of pixels changed, average colour difference %.2f%%",
          name, store, tolerance, result.getDifferencePercent()),
          new ScreenshotDiff(name, baseline, screenshot, png(result.getResult(), name)));
    }
  }

  private static byte[] png(BufferedImage image, String name) {
    try {
      ByteArrayOutputStream stream = new ByteArrayOutputStream();
      ImageIO.write(image, "png", stream);
      return stream.toByteArray();
    } catch (IOException failure) {
      throw new UncheckedIOException("Difference image of screenshot " + name + " was not encoded", failure);
    }
  }

  private static BufferedImage image(byte[] png, String subject) {
    try {
      BufferedImage image = ImageIO.read(new ByteArrayInputStream(png));
      if (image == null) {
        throw new IllegalArgumentException("The " + subject + " is not an image ImageIO can read");
      }
      return image;
    } catch (IOException failure) {
      throw new UncheckedIOException("The " + subject + " was not decoded", failure);
    }
  }

  private static String size(BufferedImage image) {
    return image.getWidth() + "x" + image.getHeight();
  }
}

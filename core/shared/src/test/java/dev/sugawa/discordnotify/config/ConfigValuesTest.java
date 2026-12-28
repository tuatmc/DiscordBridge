package dev.sugawa.discordnotify.config;

import static dev.sugawa.discordnotify.testing.TestValues.map;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ConfigValuesTest {
    @Test
    void missingValuesBecomeDefaults() {
        ConfigValues values = ConfigValues.read(path -> null);
        for (ConfigItem<?> item : ConfigItems.all()) {
            assertEquals(item.defaultValue(), values.get(item));
        }
    }

    @Test
    void unacceptableValuesBecomeDefaults() {
        for (Object value : Arrays.asList(0, 5, 4L + (1L << 32), 2.0, "2", true)) {
            assertEquals(3, readOpPermission(value), () -> "value: " + value);
        }
        Map<List<String>, Object> wrongTypes =
                map(ConfigItems.IGNORE_BOT.path(), "false", ConfigItems.CHANNEL_ID.path(), 123L);
        ConfigValues values = ConfigValues.read(wrongTypes::get);
        assertTrue(values.get(ConfigItems.IGNORE_BOT));
        assertEquals("", values.get(ConfigItems.CHANNEL_ID));
    }

    @Test
    void integersMayComeAsLong() {
        assertEquals(1, readOpPermission(1));
        assertEquals(4, readOpPermission(4L));
        assertTrue(ConfigItems.OP_PERMISSION.accepts(4L));
    }

    @Test
    void changeDoesNotPrintValue() {
        assertFalse(
                new ConfigChange<>(ConfigItems.BOT_TOKEN, "secret").toString().contains("secret"));
    }

    private static int readOpPermission(Object value) {
        return ConfigValues.read(path -> path.equals(ConfigItems.OP_PERMISSION.path()) ? value : null)
                .get(ConfigItems.OP_PERMISSION);
    }
}

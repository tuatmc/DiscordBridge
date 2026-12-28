package dev.sugawa.discordnotify.text;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.sugawa.discordnotify.language.Translations;
import dev.sugawa.discordnotify.util.Json;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/** Turns the JSON of a chat component into plain text, without the language of Minecraft. */
public final class JsonText {
    private final Translations translations;

    private JsonText(Translations translations) {
        this.translations = translations;
    }

    /** Translates and joins the component with everything in it. */
    public static String render(String componentJson, Translations translations) {
        return new JsonText(translations).render(Json.parse(componentJson));
    }

    private String render(JsonElement component) {
        if (component.isJsonPrimitive()) {
            return component.getAsString();
        }
        if (component.isJsonArray()) {
            return String.join("", renderAll(component.getAsJsonArray()));
        }
        return component.isJsonObject() ? renderObject(component.getAsJsonObject()) : "";
    }

    private List<String> renderAll(JsonArray components) {
        List<String> texts = new ArrayList<>();
        components.forEach(component -> texts.add(render(component)));
        return texts;
    }

    private String renderObject(JsonObject component) {
        return renderContents(component) + String.join("", renderArray(component, "extra"));
    }

    /** Looks at the kinds of content in the same order as Minecraft. */
    private String renderContents(JsonObject component) {
        if (component.has("text")) {
            return string(component, "text").orElse("");
        }
        if (component.has("translate")) {
            return translate(component);
        }
        if (component.has("score")) {
            return component.get("score").isJsonObject()
                    ? string(component.getAsJsonObject("score"), "value").orElse("")
                    : "";
        }
        return string(component, "selector")
                .orElseGet(() -> string(component, "keybind").map(this::keyName).orElse(""));
    }

    private String translate(JsonObject component) {
        String key = string(component, "translate").orElse("");
        String template = translations
                .find(key)
                .orElseGet(() -> string(component, "fallback").orElse(key));
        return TranslationFormat.format(template, renderArray(component, "with"));
    }

    private String keyName(String keybind) {
        return translations.find(keybind).orElse(keybind);
    }

    private List<String> renderArray(JsonObject component, String name) {
        JsonElement components = component.get(name);
        return components != null && components.isJsonArray()
                ? renderAll(components.getAsJsonArray())
                : Collections.emptyList();
    }

    private static Optional<String> string(JsonObject object, String name) {
        return Optional.ofNullable(object.get(name))
                .filter(JsonElement::isJsonPrimitive)
                .map(JsonElement::getAsString);
    }
}

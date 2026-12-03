package io.rocketbase.mail;

import com.example.custom.ForeignTable;
import io.pebbletemplates.pebble.error.PebbleException;
import io.rocketbase.mail.model.HtmlTextEmail;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThan;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class EngineCustomizerTest {

    @AfterEach
    public void restoreDefaultEngine() {
        EmailTemplateBuilder.customizeEngine(null);
    }

    private HtmlTextEmail buildSample() {
        EmailTemplateBuilder.EmailTemplateConfigBuilder builder = EmailTemplateBuilder.builder();
        return builder
                .header().text("header").and()
                .text("multi\nline").and()
                .table(new ForeignTable(builder).itemRow("label", "link-text", "http://localhost/foreign"))
                .button("button", "http://localhost").and()
                .copyright("rocketbase").url("https://www.rocketbase.io").and()
                .build();
    }

    @Test
    public void defaultEngineRendersForeignTable() {
        // when
        HtmlTextEmail email = buildSample();
        // then
        assertThat(email.getHtml(), containsString("http://localhost/foreign"));
        assertThat(email.getHtml(), containsString("link-text"));
        assertThat(email.getText(), containsString("link-text"));
    }

    @Test
    public void customizerIsAbleToReplaceValidator() {
        // given
        AtomicInteger calls = new AtomicInteger();
        EmailTemplateBuilder.customizeEngine(builder -> builder.methodAccessValidator((object, method) -> {
            calls.incrementAndGet();
            return true;
        }));
        // when
        HtmlTextEmail email = buildSample();
        // then
        assertThat(calls.get(), greaterThan(0));
        // our extension with the br-filter is still registered
        assertThat(email.getHtml(), containsString("multi<br>line"));
        assertThat(email.getHtml(), containsString("http://localhost/foreign"));
    }

    @Test
    public void customizerSettingsReachTheEngine() {
        // given
        EmailTemplateBuilder.customizeEngine(builder -> builder
                .strictVariables(true)
                .methodAccessValidator((object, method) -> false));
        // when + then: nothing is accessible anymore and strict mode turns that into an error
        assertThrows(PebbleException.class, this::buildSample);
    }

    @Test
    public void nullRestoresDefaultEngine() {
        // given
        EmailTemplateBuilder.customizeEngine(builder -> builder
                .strictVariables(true)
                .methodAccessValidator((object, method) -> false));
        // when
        EmailTemplateBuilder.customizeEngine(null);
        // then
        assertThat(buildSample().getHtml(), containsString("http://localhost/foreign"));
    }
}

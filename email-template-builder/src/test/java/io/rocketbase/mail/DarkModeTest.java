package io.rocketbase.mail;

import io.rocketbase.mail.config.TbConfiguration;
import io.rocketbase.mail.model.HtmlTextEmail;
import org.junit.jupiter.api.Test;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;

public class DarkModeTest {

    private HtmlTextEmail build(TbConfiguration configuration) {
        return EmailTemplateBuilder.builder()
                .configuration(configuration)
                .header().logo("https://localhost/logo.png").logoDark("https://localhost/logo-dark.png").and()
                .text("sample").and()
                .image("https://localhost/photo.png").srcDark("https://localhost/photo-dark.png").and()
                .build();
    }

    @Test
    public void enabledByDefault() {
        // when
        String html = build(TbConfiguration.newInstance()).getHtml();
        // then
        assertThat(html, containsString("<meta name=\"color-scheme\" content=\"light dark\">"));
        assertThat(html, containsString("style=\"color-scheme: light dark; supported-color-schemes: light dark;\""));
        assertThat(html, containsString("prefers-color-scheme: dark"));
        assertThat(html, containsString("https://localhost/logo-dark.png"));
        assertThat(html, containsString("https://localhost/photo-dark.png"));
    }

    @Test
    public void disabledPinsTheEmailToLight() {
        // given
        TbConfiguration configuration = TbConfiguration.newInstance();
        configuration.setDarkModeEnabled(false);
        // when
        String html = build(configuration).getHtml();
        // then
        assertThat(html, containsString("<meta name=\"color-scheme\" content=\"light only\">"));
        assertThat(html, containsString("style=\"color-scheme: light only; supported-color-schemes: light only;\""));
        assertThat(html, not(containsString("light dark")));
        assertThat(html, not(containsString("prefers-color-scheme")));
        assertThat(html, not(containsString("https://localhost/logo-dark.png")));
        assertThat(html, not(containsString("https://localhost/photo-dark.png")));
        assertThat(html, containsString("https://localhost/logo.png"));
    }
}

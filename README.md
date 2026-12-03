# email-template-builder

![logo](assets/logo.svg)

![build](https://github.com/rocketbase-io/email-template-builder/actions/workflows/ci.yml/badge.svg)
[![Maven Central](https://badgen.net/maven/v/maven-central/io.rocketbase.mail/email-template-builder)](https://mvnrepository.com/artifact/io.rocketbase.mail/email-template-builder)

### 📖 [Documentation](https://email-template-builder.rocketbase.io/) — guides, examples with screenshots & release notes


Let this service build your html/text emails in a fluent manner. It doesn't try to reinvent the wheel - it simply extends the given [email-template](https://postmarkapp.com/mailmason) of postmark and backed it for java to use it for many purposes.

You can write your email content fluently and the template builder cares for the correct instyling, conversation to txt version etc...


### release notes
- 2.9.x pebble 4.2
  - upgraded to pebble 4.2.0. its new default only lets templates call an allowlist of jdk methods and blocks the getters of our own classes, so the engine now ships its own **TemplateMethodAccessValidator**. it implements just pebble's MethodAccessValidator interface and renders the same under pebble 4.1 and 4.2 - whichever version maven resolves in your project
  - templates may call: methods of io.rocketbase.* and pebble's helpers, common jdk types (String, Number, Collection, Map, Optional, java.time...) and toString/equals/hashCode. getClass() and everything on Class is rejected
  - your own classes are allowed as soon as they implement one of our interfaces (custom TableLine, TableCellLink...) - nothing to register. for other classes pass their packages: **new TemplateMethodAccessValidator("com.acme.mail")**
  - new **EmailTemplateBuilder.customizeEngine(...)**: a Consumer<PebbleEngine.Builder> that runs before the engine gets built, for example to set your own validator
  - fixed **darkModeEnabled = false**: the html-tag still announced "light dark", so clients kept applying their dark defaults. a disabled dark-mode now declares "light only"
  - upgraded dependencies (commonmark 0.33.0, lombok 1.18.48, maven-compiler-plugin 3.16.0, central-publishing-maven-plugin 0.12.0, simple-java-mail 9.3.10 for tests). junit stays on 5.14.4 because junit 6 requires jdk 17

- 2.8.x escaping + gallery fixes
  - **security**: alt-attributes were rendered unescaped in ten places - an alt containing a quote could break out of the attribute and inject markup into the email. same fix applied to the copyright suffix
  - fixed galleries producing broken table markup: rows stayed unbalanced at 4, 6 and 7 photos, and an incomplete last row was padded with the wrong number of cells
  - button alignment emitted the enum name (align="RIGHT") instead of its css value
  - txt-version: galleries and space-lines were dropped entirely, and tables shipped a literal "TABLE IS NOT YET AVAILABLE ON TXT-EMAIL" to recipients. tables now render their rows, image-cells carry their url instead of a java object identity
  - fixed **ColorStyleSimple.getAllPresets()** listing BLACK_STYLE twice while BLUE_STYLE was missing
  - upgraded to colors 1.0.0, which corrects hex parsing: six-digit codes read only the first digit of each pair, so #5f7bb8 resolved to #5577bb. **button colors change accordingly** - custom hex colors now render as specified
  - build: the annotation-processor path is declared explicitly now. jdk 25 stopped discovering lombok from the classpath alone, which silently skipped all generated code
  - upgraded commonmark 0.30.0, ci matrix now covers jdk 11, 17, 21 and 25

- 2.7.x frameless + preheader
  - 2.7.1: dark-mode readability fixes (attribute/table cells stay readable, button text-color not overridden anymore), table footer-rows now apply their number-format, gallery + side-image collapse correctly on small viewports
  - new **TbConfiguration.newInstanceFrameless()** preset: no box-frame around the content, left aligned - like a personally written email (great for invitations or signature-style emails)
  - new **content.align** config (center/left) to control the placement of the content-block
  - new **preheader(...)** builder option: hidden preview-text shown by email-clients in the inbox-list
  - fixed responsive behaviour: email now correctly collapses to full width below 600px viewport
  - content.background is not hardcoded to white anymore - custom background-colors work through the whole email
  - several template fixes: title-tag condition, h3 font-size config, footer-text escaping, removed stray characters
  - upgraded dependencies (pebble 4.1.2, commonmark 0.29.0, junit 5.14.4, lombok 1.18.46)
  - note: TbContentConfig all-args constructor got an additional align parameter - use newInstance() + setters instead
  - removed obsolete gulp-based template folder (template was maintained directly for years)

- 2.6.x outlook improvements
  - 2.6.1: added space-line + extra style-settings to get outlook specials possible, minor html fixes
  - 2.6.0: improved link layouting + button margin, allow custom renderer modifications, upgraded dependencies

- 2.5.x jdk-11 baseline
  - backported to jdk-11
  - switched release process to new sonatype central publishing

- 2.x bases on new postmark templates
  - pom artifact group changed to **io.rocketbase.mail**
  - removed jsoup from dependency and changed api in many cases
  - cleaned up a lot of code
  - separated module in two pices
    - common builder
    - markdown (with markdown support)

- 1.x bases mailgun templates
  - extra dependency on jsoup for auto inlining/transpiling to text
  - doc for old api could be found in wiki

## features

- generate html and text mail via one fluent build
- just pebble-template engine as dependency
- support for the following content-types
  - Logo in the header
  - Text also with HTML support and Alignment configuration
  - Image with Alignment configuration and Link options
  - Button with custom Styling
  - Footer with HTML support and Alignment configuration
  - Copyright with dynamic Year and Link options
  - table with header, item/price, total
  - key value pairs
  - interface for tables to provide custom layouts
  - extra module to transpile markdown

## usage

## sample html/text
```java
// generate html/text content
HtmlTextEmail htmlTextEmail = builder
        .header()
        .logo("https://www.rocketbase.io/img/logo-dark.png").logoHeight(41)
        .and()
        .text("Welcome, {{name}}!").h1().center().and()
        .text("Thanks for trying [Product Name]. We’re thrilled to have you on board. To get the most out of [Product Name], do this primary next step:").and()
        .button("Do this Next", "http://localhost").blue().and()
        .text("For reference, here's your login information:").and()
        .attribute()
        .keyValue("Login Page", "{{login_url}}")
        .keyValue("Username", "{{username}}")
        .and()
        .html("If you have any questions, feel free to <a href=\"mailto:{{support_email}}\">email our customer success team</a>. (We're lightning quick at replying.) We also offer <a href=\"{{live_chat_url}}\">live chat</a> during business hours.",
                "If you have any questions, feel free to email our customer success team\n" +
                        "(We're lightning quick at replying.) We also offer live chat during business hours.").and()
        .text("Cheers,\n" +
                "The [Product Name] Team").and()
        .copyright("rocketbase").url("https://www.rocketbase.io").suffix(". All rights reserved.").and()
        .footerText("[Company Name, LLC]\n" +
                "1234 Street Rd.\n" +
                "Suite 1234").and()
        .footerImage("https://cdn.rocketbase.io/assets/loading/no-image.jpg").width(100).linkUrl("https://www.rocketbase.io").and()
        .build();

// sent email
MimeMessage message = emailSender.createMimeMessage();
MimeMessageHelper helper = new MimeMessageHelper(message,
        MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED,
        StandardCharsets.UTF_8.name());
helper.setTo(to);
helper.setSubject(subject);
helper.setText(htmlTextEmail.getText(), htmlTextEmail.getHtml());
helper.setFrom(from);
emailSender.send(message);

```

### preview HTML-Version

![sample](assets/v2-mail-sample.png)

### preview Text-Version

```
Welcome, {{name}}!

Thanks for trying [Product Name]. We=E2=80=99re thrilled to have you on boa=
rd. To get the most out of [Product Name], do this primary next step:

Do this Next -> http://localhost

For reference, here's your login information:

Login Page: {{login_url}}
Username: {{username}}


If you have any questions, feel free to email our customer success team
(We're lightning quick at replying.) We also offer live chat during business hours.

Cheers,
The [Product Name] Team
```


### sample table
```java
TbConfiguration config = TbConfiguration.newInstance();
config.getContent().setFull(true);

HtmlTextEmail htmlTextEmail = builder
        .configuration(config)
        .header().text(header).and()
        .text("Hi {{name}},").and()
        .text("Thanks for using [Product Name]. This is an invoice for your recent purchase").and()
        .tableSimple("#,##0.00 '€'")
        .headerRow("Description", "Amount")
        .itemRow("Special Product\n" +
                "Some extra explanations in separate line", BigDecimal.valueOf(1333, 2))
        .itemRow("Short service", BigDecimal.valueOf(103, 1))
        .footerRow("Total", BigDecimal.valueOf(2363, 2))
        .and()
        .button("Download PDF", "http://localhost").gray().right().and()
        .text("If you have any questions about this receipt, simply reply to this email or reach out to our support team for help.").and()
        .copyright("rocketbase").url("https://www.rocketbase.io").suffix(". All rights reserved.").and()
        .footerText("[Company Name, LLC]\n" +
                "1234 Street Rd.\n" +
                "Suite 1234").and()
        .build();
```

### preview HTML-Version

![sample-table](assets/v2-mail-sample-table.png)

### sample table with image

```java
TbConfiguration config = TbConfiguration.newInstance();
config.getContent().setWidth(800);

HtmlTextEmail htmlTextEmail = builder
        .configuration(config)
        .header().text(header).and()
        .text("Hi {{name}},").and()
        .text("Thanks for using [Product Name]. This is an invoice for your recent purchase").and()
        .tableSimpleWithImage("#,##0.00 '€'")
        .headerRow("Preview", "Description", "Amount")
        .itemRow("https://cdn.shopify.com/s/files/1/0255/1211/6260/products/TCW1142-07052_small.jpg?v=1589200198", "Damen Harbour Tanktop × 1\n" +
                "QUARTZ PINK / S", BigDecimal.valueOf(4995, 2))
        .itemRow("https://cdn.shopify.com/s/files/1/0255/1211/6260/products/TCM1886-0718_201_fdf0be52-639f-4ea8-9143-6bd75e0821b1_small.jpg?v=1583509609", "Herren ten Classic T-Shirt\n"+
                "FOREST GREEN HEATHER / XL", BigDecimal.valueOf(3995, 2))
        .itemRow("https://cdn.shopify.com/s/files/1/0255/1211/6260/products/TCM1939-0439_1332_da6f3e7c-e18d-4778-be97-c6c0b482b643_small.jpg?v=1583509671", "Herren Joshua Hanfshorts\n" +
                "DARK OCEAN BLUE / XL", BigDecimal.valueOf(6995, 2))
        .footerRow("Sum", BigDecimal.valueOf(15985, 2))
        .footerRow("Code - PLANT5", BigDecimal.valueOf(-799, 2))
        .footerRow("Total incl. Tax\n", BigDecimal.valueOf(15186, 2))
        .and()
        .button("Download PDF", "http://localhost").gray().right().and()
        .text("If you have any questions about this receipt, simply reply to this email or reach out to our support team for help.").and()
        .copyright("rocketbase").url("https://www.rocketbase.io").suffix(". All rights reserved.").and()
        .footerText("[Company Name, LLC]\n" +
                "1234 Street Rd.\n" +
                "Suite 1234").and()
        .build();
```

### preview HTML-Version

![sample-table](assets/v2-mail-sample-table-image.png)

A custom table example could be found in [wiki](https://github.com/rocketbase-io/email-template-builder/wiki/Custom-Table).

## testing

```
docker run --rm -it -p 5555:80 -p 2525:25 rnwood/smtp4dev
```

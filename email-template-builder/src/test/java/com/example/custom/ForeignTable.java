package com.example.custom;

import io.rocketbase.mail.EmailTemplateBuilder;
import io.rocketbase.mail.TableLine;
import io.rocketbase.mail.model.HtmlTextEmail;
import io.rocketbase.mail.table.ColumnConfig;
import io.rocketbase.mail.table.TableCellLink;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * a table as an application would write it: outside of io.rocketbase.* and without lombok
 */
public class ForeignTable implements TableLine {

    private final EmailTemplateBuilder.EmailTemplateConfigBuilder builder;
    private final List<List<Object>> itemRows = new ArrayList<>();

    public ForeignTable(EmailTemplateBuilder.EmailTemplateConfigBuilder builder) {
        this.builder = builder;
    }

    public ForeignTable itemRow(String label, String linkText, String linkUrl) {
        itemRows.add(Arrays.asList(label, new ForeignLink(linkText, linkUrl)));
        return this;
    }

    @Override
    public List<ColumnConfig> getHeader() {
        return Arrays.asList(new ColumnConfig(), new ColumnConfig());
    }

    @Override
    public List<ColumnConfig> getItem() {
        return Arrays.asList(new ColumnConfig(), new ColumnConfig());
    }

    @Override
    public List<ColumnConfig> getFooter() {
        return Arrays.asList(new ColumnConfig(), new ColumnConfig());
    }

    @Override
    public List<List<Object>> getHeaderRows() {
        return Arrays.asList(Arrays.asList("Label", "Link"));
    }

    @Override
    public List<List<Object>> getItemRows() {
        return itemRows;
    }

    @Override
    public List<List<Object>> getFooterRows() {
        return new ArrayList<>();
    }

    @Override
    public EmailTemplateBuilder.EmailTemplateConfigBuilder and() {
        return builder;
    }

    @Override
    public HtmlTextEmail build() {
        return builder.build();
    }

    public static class ForeignLink implements TableCellLink {

        private final String text;
        private final String linkUrl;

        public ForeignLink(String text, String linkUrl) {
            this.text = text;
            this.linkUrl = linkUrl;
        }

        @Override
        public String getText() {
            return text;
        }

        @Override
        public String getLinkUrl() {
            return linkUrl;
        }

        // not part of TableCellLink
        public String getSecret() {
            return "secret";
        }
    }
}

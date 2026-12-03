package io.rocketbase.mail;

import com.example.custom.ForeignTable;
import com.example.custom.ForeignValue;
import io.rocketbase.mail.config.TbConfiguration;
import io.rocketbase.mail.styling.Alignment;
import io.rocketbase.mail.table.ColumnConfig;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class TemplateMethodAccessValidatorTest {

    private final TemplateMethodAccessValidator validator = new TemplateMethodAccessValidator();

    @Test
    public void allowsOwnClasses() throws Exception {
        assertTrue(validator.isMethodAccessAllowed(TbConfiguration.newInstance(), TbConfiguration.class.getMethod("getFont")));
        assertTrue(validator.isMethodAccessAllowed(new ColumnConfig(), ColumnConfig.class.getMethod("getAlignment")));
        assertTrue(validator.isMethodAccessAllowed(Alignment.RIGHT, Alignment.class.getMethod("getValue")));
    }

    @Test
    public void allowsPebbleHelpers() throws Exception {
        Class<?> pebbleHelper = io.pebbletemplates.pebble.template.PebbleTemplate.class;
        assertTrue(validator.isMethodAccessAllowed(null, pebbleHelper.getMethod("getName")));
    }

    @Test
    public void allowsJdkValueAndCollectionTypes() throws Exception {
        assertTrue(validator.isMethodAccessAllowed("abc", String.class.getMethod("toUpperCase")));
        assertTrue(validator.isMethodAccessAllowed(BigDecimal.ONE, BigDecimal.class.getMethod("intValue")));
        assertTrue(validator.isMethodAccessAllowed(Boolean.TRUE, Boolean.class.getMethod("booleanValue")));
        assertTrue(validator.isMethodAccessAllowed('a', Character.class.getMethod("charValue")));
        assertTrue(validator.isMethodAccessAllowed(Alignment.RIGHT, Enum.class.getMethod("name")));
        assertTrue(validator.isMethodAccessAllowed(List.of(1), List.class.getMethod("size")));
        assertTrue(validator.isMethodAccessAllowed(Map.of(), Map.class.getMethod("isEmpty")));
        assertTrue(validator.isMethodAccessAllowed(Map.entry("k", "v"), Map.Entry.class.getMethod("getKey")));
        assertTrue(validator.isMethodAccessAllowed(List.of(1).iterator(), java.util.Iterator.class.getMethod("hasNext")));
        assertTrue(validator.isMethodAccessAllowed(Optional.of(1), Optional.class.getMethod("isPresent")));
        assertTrue(validator.isMethodAccessAllowed(LocalDate.now(), LocalDate.class.getMethod("getYear")));
    }

    @Test
    public void allowsObjectMethods() throws Exception {
        Thread foreign = Thread.currentThread();
        assertTrue(validator.isMethodAccessAllowed(foreign, Object.class.getMethod("toString")));
        assertTrue(validator.isMethodAccessAllowed(foreign, Object.class.getMethod("hashCode")));
        assertTrue(validator.isMethodAccessAllowed(foreign, Object.class.getMethod("equals", Object.class)));
        // overridden within a foreign class
        assertTrue(validator.isMethodAccessAllowed(foreign, Thread.class.getMethod("toString")));
    }

    @Test
    public void allowsForeignImplementationsOfOwnInterfaces() throws Exception {
        ForeignTable table = new ForeignTable(EmailTemplateBuilder.builder());
        assertTrue(validator.isMethodAccessAllowed(table, ForeignTable.class.getMethod("getItemRows")));
        // default method inherited from TableLine
        assertTrue(validator.isMethodAccessAllowed(table, ForeignTable.class.getMethod("getType")));

        ForeignTable.ForeignLink link = new ForeignTable.ForeignLink("text", "http://localhost");
        assertTrue(validator.isMethodAccessAllowed(link, ForeignTable.ForeignLink.class.getMethod("getLinkUrl")));
        // declared by TableCell, the parent of the implemented interface
        assertTrue(validator.isMethodAccessAllowed(link, ForeignTable.ForeignLink.class.getMethod("getType")));
    }

    @Test
    public void allowsAllMethodsOfForeignImplementations() throws Exception {
        // implementing one of our interfaces opens the whole class
        ForeignTable.ForeignLink link = new ForeignTable.ForeignLink("text", "http://localhost");
        assertTrue(validator.isMethodAccessAllowed(link, ForeignTable.ForeignLink.class.getMethod("getSecret")));
        // but still no way into reflection
        assertFalse(validator.isMethodAccessAllowed(link, ForeignTable.ForeignLink.class.getMethod("getClass")));
    }

    @Test
    public void rejectsForeignClassesWithoutOwnInterface() throws Exception {
        assertFalse(validator.isMethodAccessAllowed(new ForeignValue(), ForeignValue.class.getMethod("getName")));
    }

    @Test
    public void allowsAdditionalPackages() throws Exception {
        ForeignValue value = new ForeignValue();
        for (String configured : new String[]{"com.example.custom", "com.example.custom.", " com.example "}) {
            TemplateMethodAccessValidator extended = new TemplateMethodAccessValidator(configured);
            assertTrue(extended.isMethodAccessAllowed(value, ForeignValue.class.getMethod("getName")), configured);
            assertFalse(extended.isMethodAccessAllowed(value, ForeignValue.class.getMethod("getType")), configured);
            assertFalse(extended.isMethodAccessAllowed(value, ForeignValue.class.getMethod("getClass")), configured);
            assertFalse(extended.isMethodAccessAllowed(Thread.currentThread(), Thread.class.getMethod("getName")), configured);
        }
        // a package name only matches whole segments
        assertFalse(new TemplateMethodAccessValidator("com.example.cust")
                .isMethodAccessAllowed(value, ForeignValue.class.getMethod("getName")));
        assertThrows(IllegalArgumentException.class, () -> new TemplateMethodAccessValidator(" "));
    }

    @Test
    public void rejectsReflectionAndForeignTypes() throws Exception {
        assertFalse(validator.isMethodAccessAllowed("abc", Object.class.getMethod("getClass")));
        assertFalse(validator.isMethodAccessAllowed(TbConfiguration.newInstance(), Object.class.getMethod("getClass")));
        assertFalse(validator.isMethodAccessAllowed(new ForeignTable(EmailTemplateBuilder.builder()), ForeignTable.class.getMethod("getClass")));
        assertFalse(validator.isMethodAccessAllowed(Alignment.RIGHT, Enum.class.getMethod("getDeclaringClass")));
        assertFalse(validator.isMethodAccessAllowed(String.class, Class.class.getMethod("getClassLoader")));
        assertFalse(validator.isMethodAccessAllowed(String.class, Class.class.getMethod("getName")));
        assertFalse(validator.isMethodAccessAllowed(String.class, Class.class.getMethod("toGenericString")));
        assertFalse(validator.isMethodAccessAllowed(Runtime.getRuntime(), Runtime.class.getMethod("availableProcessors")));
        assertFalse(validator.isMethodAccessAllowed(Thread.currentThread(), Thread.class.getMethod("getName")));
        assertFalse(validator.isMethodAccessAllowed(Thread.currentThread(), Object.class.getMethod("notifyAll")));
    }
}

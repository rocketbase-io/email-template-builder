package com.example.custom;

/**
 * a class of an application that has no relation to io.rocketbase.*
 */
public class ForeignValue {

    public String getName() {
        return "name";
    }

    public Class<?> getType() {
        return ForeignValue.class;
    }
}
